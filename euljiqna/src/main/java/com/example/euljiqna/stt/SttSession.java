package com.example.euljiqna.stt;

import io.github.givimad.whisperjni.*;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;


@Slf4j
class SttSession implements Closeable {
    private final WebSocketSession ws;

    // ffmpeg 파이프
    private Process ffmpeg;
    private OutputStream ffIn;    // webm/opus 청크 → ffmpeg stdin
    private InputStream ffOut;    // ffmpeg stdout → RAW PCM(s16le)

    // RAW PCM 누적 버퍼
    private final ByteArrayOutputStream pcmBuf = new ByteArrayOutputStream(1 << 20);

    // 주기 인식: 스케줄러(가볍게) + STT 전용 풀(무거운 일)
    private final ScheduledExecutorService tick = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "stt-tick");
        t.setDaemon(true);
        return t;
    });
    private final ExecutorService sttPool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "stt-worker");
        t.setDaemon(true);
        return t;
    });

    // 상태 관리
    private volatile boolean closed = false;
    private volatile boolean closingRequested = false;        // 클라이언트 stop 신호 수신 후 true
    private final AtomicInteger inflight = new AtomicInteger(0); // 진행 중 STT 작업 수
    private final AtomicBoolean recognizing = new AtomicBoolean(false); // 중복 실행 방지
    private ScheduledFuture<?> tickFuture;

    // 🔎 디버그 WAV 1회 덤프 플래그
    private static final AtomicBoolean dumpedOnce = new AtomicBoolean(false);

    // whisper 전역 컨텍스트(앱 내 1회 로드)
    private static final WhisperJNI whisper;
    private static final WhisperContext ctx;

    static {
        // 안전망: CPU 모드 강제
        System.setProperty("GGML_NO_GPU", "1");
        System.setProperty("GGML_ENABLE_DML", "0");
        System.setProperty("GGML_ENABLE_CUDA", "0");
        System.setProperty("WHISPER_JNI_DISABLE_GPU", "1");

        try {
            WhisperJNI.loadLibrary();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load whisper-jni native library", e);
        }

        whisper = new WhisperJNI();

        File model = copyResourceToTemp("/models/ggml-tiny.bin", "ggml-tiny.bin"); // tiny로 테스트 권장
        try {
            ctx = whisper.init(model.toPath());
        } catch (IOException e) {
            throw new IllegalStateException("Model init failed", e);
        }
        log.info("Whisper ready: {}", model.getAbsolutePath());
    }

    // 샘플/윈도우 설정 (지연↓)
    private static final int SAMPLE_RATE = 16000;
    private static final int BYTES_PER_SAMPLE = 2; // s16le
    private static final int WINDOW_SEC = 2;       // 최근 2초만 인식 (기존 3초 → 2초)
    private static final int OVERLAP_MS = 700;    // 1초 꼬리 유지(= 약 1초 hop)
    private static final int MIN_SEC = 1;          // 최소 1초 쌓이면 시도

    // partial 억제(동일문구/너무 잦은 전송 방지)
    private volatile String lastSentPartial = "";
    private volatile long lastPartialSentAt = 0L;
    private static final long PARTIAL_DEBOUNCE_MS = 350; // 220ms 이상 간격일 때만 전송
    private static final int  MIN_PARTIAL_DELTA   = 3;   // 최소 3글자 이상 변화 시에만 전송

    @SneakyThrows
    SttSession(WebSocketSession ws) {
        this.ws = ws;

        // ffmpeg: stdin(webm/opus) -> stdout(RAW PCM s16le 16k mono)
        // stderr를 stdout에 섞지 않는다(PCM 오염 방지).
        ffmpeg = new ProcessBuilder(
                "ffmpeg",
                "-hide_banner",
                "-loglevel", "error",
                "-nostats",
                "-i", "pipe:0",
                "-ac", "1", "-ar", "16000",
                "-f", "s16le", "pipe:1"
        ).start();
        log.info("🎬 ffmpeg process started, PID={}", ffmpeg.pid());

        ffIn = ffmpeg.getOutputStream();
        ffOut = ffmpeg.getInputStream();

        // ffmpeg stdout → pcmBuf 로 계속 빨아들이기
        Thread pump = new Thread(() -> {
            byte[] buf = new byte[8192];
            int n;
            try {
                while ((n = ffOut.read(buf)) != -1) {
                    synchronized (pcmBuf) {
                        pcmBuf.write(buf, 0, n);
                    }
                    log.debug("ffmpeg -> pcm bytes {}", n);
                }
            } catch (IOException ignore) {}
        }, "ffmpeg-pump");
        pump.setDaemon(true);
        pump.start();

        // 300ms 마다 조건 확인 → 무거운 whisper.full은 전용 풀에 제출
        tickFuture = tick.scheduleAtFixedRate(() -> {
            try { maybeEnqueueRecognize(); } catch (Exception e) { log.error("tick error", e); }
        }, 400, 300, TimeUnit.MILLISECONDS);
    }

    /** 브라우저에서 온 webm/opus 바이너리 청크 */
    void onChunk(ByteBuffer webmChunk) {
        if (closed || !ws.isOpen()) return;
        if (ffmpeg == null || !ffmpeg.isAlive() || ffIn == null) {
            log.warn("onChunk skipped: ffmpeg not ready/alive");
            return;
        }
        try {
            int sz = webmChunk.remaining();
            byte[] data = new byte[sz];
            webmChunk.get(data);
            ffIn.write(data);
            ffIn.flush();
            log.debug("recv chunk bytes={}", sz);
        } catch (IOException e) {
            log.error("ffmpeg stdin write error", e);
        }
    }

    /** 클라이언트가 녹음 종료(입력 끝) 신호를 보낼 때 호출 */
    void onClientStop() {
        if (closingRequested) return;
        closingRequested = true;

        // 1) 현재까지 쌓인 PCM 스냅샷
        byte[] snapshot;
        synchronized (pcmBuf) {
            snapshot = pcmBuf.toByteArray();
        }

        // 2) 스케줄러 중단
        try { if (tickFuture != null) tickFuture.cancel(true); } catch (Exception ignore) {}

        // 3) 진행 중 작업이 있으면 잠깐 대기(최대 1.5초)
        long waitUntil = System.currentTimeMillis() + 1500;
        while (inflight.get() > 0 && System.currentTimeMillis() < waitUntil) {
            try { Thread.sleep(50); } catch (InterruptedException ignore) {}
        }

        try {
            if (snapshot.length >= SAMPLE_RATE * BYTES_PER_SAMPLE) {
                doWhisperAndSend(snapshot, /*forceFinal*/ true);
            }
        } catch (Throwable t) {
            log.warn("final recognize on stop failed: {}", t.toString());
        }

        // 4) 최종 알림 후 서버가 소켓 닫기
        try {
            if (!closed && ws.isOpen()) {
                ws.sendMessage(new TextMessage("{\"type\":\"stt_done\"}"));
            }
        } catch (IOException ignore) {}

        close();
    }

    /** 조건 충족 시 STT 작업을 큐에 제출 */
    private void maybeEnqueueRecognize() {
        if (closed || !ws.isOpen()) return;
        if (ffmpeg == null || !ffmpeg.isAlive()) {
            log.warn("tick aborted: ffmpeg not alive");
            return;
        }
        if (recognizing.get()) return;

        byte[] snapshot;
        synchronized (pcmBuf) {
            snapshot = pcmBuf.toByteArray();
        }
        int minBytes = SAMPLE_RATE * BYTES_PER_SAMPLE * MIN_SEC;
        if (snapshot.length < minBytes) return;

        // 🔇 무성(침묵)으로 추정되면 큐 제출 생략
        if (isLikelySilence(snapshot)) {
            log.debug("skip enqueue: likely silence");
            return;
        }

        // 최근 WINDOW_SEC 초만 사용
        int maxBytes = SAMPLE_RATE * BYTES_PER_SAMPLE * WINDOW_SEC;
        if (snapshot.length > maxBytes) {
            byte[] tail = new byte[maxBytes];
            System.arraycopy(snapshot, snapshot.length - maxBytes, tail, 0, maxBytes);
            snapshot = tail;
        }

        recognizing.set(true);
        inflight.incrementAndGet();
        final byte[] taskPcm = snapshot;

        sttPool.submit(() -> {
            try {
                doWhisperAndSend(taskPcm, /*forceFinal*/ false);
            } catch (Throwable t) {
                log.error("stt task error", t);
            } finally {
                recognizing.set(false);
                if (inflight.decrementAndGet() == 0) {
                    tryCloseIfIdle();
                }
            }
        });
    }

    /** 실제 Whisper 호출 + WS 전송 + 버퍼 슬라이딩 처리 */
    private void doWhisperAndSend(byte[] pcm, boolean forceFinal) throws Exception {
        // 🔎 디버그: 현재 버퍼를 WAV로 1회만 덤프
        debugDumpOnce(pcm);

        float[] samples = pcm16leToFloat(pcm);

        WhisperFullParams params = new WhisperFullParams();
        tryInvoke(params, "setLanguage",        String.class,  "ko");
        tryInvoke(params, "setTranslate",       boolean.class, false);
        tryInvoke(params, "setNoTimestamps",    boolean.class, true);
        tryInvoke(params, "setPrintTimestamps", boolean.class, false);
        tryInvoke(params, "setTokenTimestamps", boolean.class, false);
        tryInvoke(params, "setSingleSegment",   boolean.class, true);

        // 리플렉션 실패 대비 필드도 시도
        trySetField(params, "language",         "ko");
        trySetField(params, "translate",        false);
        trySetField(params, "no_timestamps",    true);
        trySetField(params, "print_timestamps", false);
        trySetField(params, "token_timestamps", false);
        trySetField(params, "single_segment",   true);

        long t0 = System.currentTimeMillis();
        int rc;
        synchronized (ctx) {  // whisper context는 스레드 불안전 → 동기화
            rc = whisper.full(ctx, params, samples, samples.length);
        }
        long took = System.currentTimeMillis() - t0;
        log.info("✅ whisper.full done: rc={} ({} ms)", rc, took);
        if (rc != 0) return;

        int seg = whisper.fullNSegments(ctx);
        if (seg == 0) return;

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < seg; i++) {
            sb.append(whisper.fullGetSegmentText(ctx, i));
        }
        String text = sb.toString().trim();

        // 📝 결과 로그
        log.debug("whisper text len={}, text='{}'", text.length(), text);
        if (text.isEmpty()) return;

        boolean isFinalPunct = text.endsWith("다.") || text.endsWith("요.") || text.endsWith("!") || text.endsWith("?");
        boolean isFinal = forceFinal || isFinalPunct;

        // 중복 partial 억제
        if (!isFinal) {
            long now = System.currentTimeMillis();

            String norm = normalize(text);
            String last = normalize(lastSentPartial);

            boolean tooSoon = (now - lastPartialSentAt) < PARTIAL_DEBOUNCE_MS;
            boolean noMeaningfulGrowth =
                    // 1) 완전 동일
                    norm.equals(last)
                            // 2) 거의 같고 길이 증가가 너무 작음
                            || (norm.startsWith(last) && (norm.length() - last.length()) < MIN_PARTIAL_DELTA)
                            // 3) 반대로 last가 더 길지만 거의 같음(오버랩 재해석)
                            || (last.startsWith(norm) && (last.length() - norm.length()) < MIN_PARTIAL_DELTA);

            if (tooSoon || noMeaningfulGrowth) {
                log.debug("partial suppressed: tooSoon={} noMeaningfulGrowth={}", tooSoon, noMeaningfulGrowth);
                slideBufferAndReturn(pcm);
                return;
            }

            lastSentPartial   = text;
            lastPartialSentAt = now;
        } else {
            lastSentPartial = "";
        }

        // 전송
        try {
            if (!closed && ws.isOpen()) {
                String payload = "{\"type\":\"" + (isFinal ? "final" : "partial") + "\",\"text\":" + json(text) + "}";
                log.info("WS->client {}: {}", isFinal ? "FINAL" : "PARTIAL", text);
                ws.sendMessage(new TextMessage(payload));
            } else {
                slideBufferAndReturn(pcm);
                return;
            }
        } catch (Exception sendErr) {
            log.warn("ws send failed (will close): {}", sendErr.toString());
            close();
            return;
        }

        slideBufferAndReturn(pcm);
    }

    private void slideBufferAndReturn(byte[] pcm) {
        // 버퍼 슬라이딩: OVERLAP_MS 꼬리 유지
        int tailBytes = (SAMPLE_RATE * BYTES_PER_SAMPLE * OVERLAP_MS) / 1000;
        synchronized (pcmBuf) {
            pcmBuf.reset();
            if (pcm.length > tailBytes) {
                pcmBuf.write(pcm, pcm.length - tailBytes, tailBytes);
            } else if (pcm.length > 0) {
                pcmBuf.write(pcm, 0, pcm.length);
            }
        }
    }

    /** 모든 작업이 끝났고 클라가 종료를 요청한 경우 WS를 닫는다 */
    private void tryCloseIfIdle() {
        if (closingRequested && inflight.get() == 0) {
            try {
                if (!closed && ws.isOpen()) {
                    ws.sendMessage(new TextMessage("{\"type\":\"stt_done\"}"));
                }
            } catch (IOException ignore) {}
            close();
        }
    }

    /** RAW PCM s16le(16k mono) -> float[-1..1] */
    private static float[] pcm16leToFloat(byte[] pcm) {
        int n = pcm.length / 2;
        float[] out = new float[n];
        for (int i = 0, j = 0; i < n; i++, j += 2) {
            int lo = pcm[j] & 0xFF;
            int hi = pcm[j + 1] << 8;
            short s = (short) (hi | lo);
            out[i] = s / 32768f;
        }
        return out;
    }

    private static String json(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static String normalize(String s) {
        if (s == null) return "";
        // 공백 정리 + 흔한 말끝/구두점 제거로 유사도 민감도 낮춤
        String t = s.trim()
                .replaceAll("\\s+", " ")
                .replaceAll("[…··,\\.]{1,}$", ""); // 끝의 …, ., , 같은 것 제거
        return t;
    }

    private static void tryInvoke(Object obj, String method, Class<?> argType, Object val) {
        try {
            var m = obj.getClass().getMethod(method, argType);
            m.invoke(obj, val);
        } catch (Throwable ignore) {}
    }

    private static void trySetField(Object obj, String field, Object val) {
        try {
            var f = obj.getClass().getField(field);
            f.set(obj, val);
        } catch (Throwable ignore) {}
    }

    // 🔇 간단 RMS 기반 무성 판단
    private boolean isLikelySilence(byte[] pcm) {
        int samples = pcm.length / 2;
        if (samples == 0) return true;
        int step = Math.max(1, samples / 2000); // 최대 2000샘플만 검사
        long sum = 0; int cnt = 0;
        for (int i = 0, j = 0; i < samples && j + 1 < pcm.length; i += step, j = i * 2) {
            int lo = pcm[j] & 0xFF;
            int hi = pcm[j + 1] << 8;
            short s = (short) (hi | lo);
            sum += Math.abs(s);
            cnt++;
        }
        int avg = cnt == 0 ? 0 : (int)(sum / cnt);
        // 환경에 따라 조정 (300~1200 권장). 기본 500.
        return avg < 500;
    }

    // 🔎 WAV 디버그 1회 덤프
    private void debugDumpOnce(byte[] pcm) {
        if (!dumpedOnce.compareAndSet(false, true)) return;
        try {
            File f = new File(System.getProperty("java.io.tmpdir"), "stt_debug.wav");
            try (FileOutputStream out = new FileOutputStream(f)) {
                writeWavHeader(out, SAMPLE_RATE, 1, 16, pcm.length);
                out.write(pcm);
            }
            log.info("🔎 Wrote debug wav: {}", f.getAbsolutePath());
        } catch (Exception e) {
            log.warn("debug wav dump failed: {}", e.toString());
        }
    }

    private static void writeWavHeader(OutputStream out, int sampleRate, int channels, int bitsPerSample, int dataLen) throws IOException {
        int byteRate = sampleRate * channels * bitsPerSample / 8;
        int blockAlign = channels * bitsPerSample / 8;
        int chunkSize = 36 + dataLen;
        DataOutputStream d = new DataOutputStream(out);
        d.writeBytes("RIFF");
        d.writeInt(Integer.reverseBytes(chunkSize));
        d.writeBytes("WAVE");
        d.writeBytes("fmt ");
        d.writeInt(Integer.reverseBytes(16));
        d.writeShort(Short.reverseBytes((short)1)); // PCM
        d.writeShort(Short.reverseBytes((short)channels));
        d.writeInt(Integer.reverseBytes(sampleRate));
        d.writeInt(Integer.reverseBytes(byteRate));
        d.writeShort(Short.reverseBytes((short)blockAlign));
        d.writeShort(Short.reverseBytes((short)bitsPerSample));
        d.writeBytes("data");
        d.writeInt(Integer.reverseBytes(dataLen));
    }

    private static File copyResourceToTemp(String cp, String fileName) {
        try {
            String fsPath = System.getenv("WHISPER_MODEL");
            if (fsPath == null) fsPath = System.getProperty("whisper.model");
            if (fsPath != null) {
                File f = new File(fsPath);
                if (f.isFile()) return f;
            }

            File tmp = Files.createTempFile("whisper-model-", fileName).toFile();
            tmp.deleteOnExit();

            InputStream in = SttSession.class.getResourceAsStream(cp);
            if (in == null) {
                String noSlash = cp.startsWith("/") ? cp.substring(1) : cp;
                in = Thread.currentThread().getContextClassLoader().getResourceAsStream(noSlash);
            }
            if (in == null) {
                throw new FileNotFoundException(
                        "Resource not found: " + cp +
                                " (put it at src/main/resources" + cp + " or set WHISPER_MODEL=/abs/path)"
                );
            }

            try (final InputStream fin = in; OutputStream out = new FileOutputStream(tmp)) {
                fin.transferTo(out);
            }
            return tmp;
        } catch (IOException e) {
            throw new RuntimeException("Model load failed for: " + cp, e);
        }
    }

    @Override
    public void close() {
        closed = true;
        try { if (tickFuture != null) tickFuture.cancel(true); } catch (Exception ignore) {}
        try { tick.shutdownNow(); } catch (Exception ignore) {}
        try { sttPool.shutdownNow(); } catch (Exception ignore) {}
        try { if (ffIn != null) ffIn.close(); } catch (Exception ignore) {}
        try { if (ffOut != null) ffOut.close(); } catch (Exception ignore) {}
        try {
            if (ffmpeg != null) {
                ffmpeg.destroy();
                ffmpeg.waitFor(200, TimeUnit.MILLISECONDS);
            }
        } catch (Exception ignore) {}
    }
}
