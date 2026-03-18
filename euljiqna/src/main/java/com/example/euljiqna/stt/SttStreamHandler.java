package com.example.euljiqna.stt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class SttStreamHandler extends BinaryWebSocketHandler implements WebSocketHandler {
    private final StreamSessionFactory factory;
    private final ConcurrentHashMap<String, SttSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession s) {
        sessions.put(s.getId(), factory.create(s));
        log.debug("STT WS established: {}", s.getId());

    }

    @Override
    protected void handleBinaryMessage(WebSocketSession s, BinaryMessage m) {
        SttSession ss = sessions.get(s.getId());
        if (ss == null) return;

        // 클라이언트에서 보내는 8바이트 헤더(LE): [seq(uint32), size(uint32)] 제거
        ByteBuffer payload = m.getPayload();
        if (payload == null) return;

        // BinaryMessage.getPayload()는 읽기 전용일 수 있어 복제본 사용
        ByteBuffer buf = payload.slice().order(ByteOrder.LITTLE_ENDIAN);

        if (buf.remaining() >= 8) {
            int headerPos = buf.position();
            int seq = buf.getInt();     // little-endian
            int size = buf.getInt();    // little-endian
            int remaining = buf.remaining();

            if (size >= 0 && size <= remaining) {
                // 헤더 제거 후 오디오 바이트만 슬라이스
                ByteBuffer audio = slice(buf, buf.position(), buf.position() + size);
                if (log.isDebugEnabled()) {
                    log.debug("recv packet seq={} size={} (rawRemaining={})", seq, size, remaining);
                }
                ss.onChunk(audio);
                return;
            } else {
                // 사이즈 불일치: 구버전/혼합 트래픽 대비 안전하게 원본 전달
                if (log.isDebugEnabled()) {
                    log.debug("header size mismatch: seq={}, size={}, remaining={}, fallback=raw", seq, size, remaining);
                }
                // 헤더를 롤백하여 원본 전체 전달
                buf.position(headerPos);
                ss.onChunk(buf);
                return;
            }
        }

        // 8바이트 미만: 구버전 클라이언트(헤더 없음) 가정
        ss.onChunk(buf);
    }

    @Override
    protected void handleTextMessage(WebSocketSession s, TextMessage m) {
        String txt = m.getPayload();
        if (txt == null) return;

        // 가장 간단한 방식으로 type만 추출 (빠르고 의존성 없음)
        // 형식 예: {"type":"start", ...}
        String type = extractType(txt);

        if ("stop".equals(type)) {
            log.debug("Client stop requested: {}", s.getId());
            SttSession ss = sessions.get(s.getId());
            if (ss != null) ss.onClientStop();
            return;
        }

        if ("ping".equals(type)) {
            // keepalive: Pong으로 응답
            try {
                s.sendMessage(new PongMessage());
            } catch (Exception e) {
                log.warn("Failed to send Pong: {}", e.toString());
            }
            return;
        }

        if ("start".equals(type)) {
            // 선택 옵션 로깅 (mimeType, enablePartial, lang 등) — 서버 파이프라인에 쓰고 싶으면 여기서 전달하도록 확장
            Map<String, String> kv = fastParseKeyValues(txt, "mimeType", "enablePartial", "lang");
            log.debug("Client session start: {}", kv);
            // (선택) SttSession에 옵션 전달하는 API가 있다면 여기서 호출
            // 예) if (ss instanceof SupportsClientOptions o) o.apply(kv);
            return;
        }

        // 그 외 텍스트는 무시 (프로토콜 외 메시지)
        if (txt.contains("\"type\":\"stop\"")) { // 구버전 호환
            log.debug("Client stop requested(legacy match): {}", s.getId());
            SttSession ss = sessions.get(s.getId());
            if (ss != null) ss.onClientStop();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession s, CloseStatus st) {
        log.debug("STT WS closed: {} ({})", s.getId(), st);
        var ss = sessions.remove(s.getId());
        if (ss != null) ss.close();
    }

    @Override
    public void handleTransportError(WebSocketSession s, Throwable ex) {
        log.warn("WS transport error: {}", ex.toString());
        var ss = sessions.remove(s.getId());
        if (ss != null) ss.close();
    }

    // WebSocketHandler 인터페이스 구현용 (BinaryWebSocketHandler가 이미 대부분 처리)
    @Override
    public void handleMessage(WebSocketSession s, WebSocketMessage<?> message) throws Exception {
        if (message instanceof TextMessage tm) handleTextMessage(s, tm);
        else if (message instanceof BinaryMessage bm) handleBinaryMessage(s, bm);
        else if (message instanceof PongMessage) { /* no-op */ }
    }

    /* -------------------- helpers -------------------- */

    private static ByteBuffer slice(ByteBuffer src, int start, int end) {
        int originalPos = src.position();
        int originalLim = src.limit();
        try {
            src.position(start);
            src.limit(end);
            // slice()는 현재 position~limit 뷰를 생성
            return src.slice().order(ByteOrder.LITTLE_ENDIAN);
        } finally {
            src.position(originalPos);
            src.limit(originalLim);
        }
    }

    // 아주 가벼운 type 추출기 (JSON 파서 없이 동작)
    private static String extractType(String json) {
        int i = json.indexOf("\"type\"");
        if (i < 0) return null;
        int c = json.indexOf(':', i);
        if (c < 0) return null;
        int q1 = json.indexOf('"', c + 1);
        if (q1 < 0) return null;
        int q2 = json.indexOf('"', q1 + 1);
        if (q2 < 0) return null;
        return json.substring(q1 + 1, q2);
    }

    // 필요한 키만 빠르게 파싱 (따옴표로 둘러싸인 단순 문자열 값에 한함)
    private static Map<String, String> fastParseKeyValues(String json, String... keys) {
        java.util.HashMap<String, String> map = new java.util.HashMap<>();
        for (String k : keys) {
            String v = extractString(json, k);
            if (v != null) map.put(k, v);
        }
        return map;
    }

    private static String extractString(String json, String key) {
        String pat = "\"" + key + "\"";
        int i = json.indexOf(pat);
        if (i < 0) return null;
        int c = json.indexOf(':', i + pat.length());
        if (c < 0) return null;
        int q1 = json.indexOf('"', c + 1);
        if (q1 < 0) return null;
        int q2 = json.indexOf('"', q1 + 1);
        if (q2 < 0) return null;
        return json.substring(q1 + 1, q2);
    }
}
