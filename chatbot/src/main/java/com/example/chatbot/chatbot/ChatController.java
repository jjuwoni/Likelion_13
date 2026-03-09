package com.example.chatbot.chatbot;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ConversationRepo convs;
    private final MessageRepo messages;
    private final BotService bot;
    private final SseHub sse;

    public ChatController(ConversationRepo convs, MessageRepo messages, BotService bot, SseHub sse) {
        this.convs = convs; this.messages = messages; this.bot = bot; this.sse = sse;
    }

    /** 1) 질문 접수(없으면 conv 생성) — JWT의 사용자로 강제 */
    @PostMapping
    public ChatPostRes post(@RequestBody ChatPostReq req, Authentication auth) {
        String userId = auth.getName(); //  토큰에서 사용자
        String convId = req.convId();

        if (convId == null || convId.isBlank()) {
            Conversation c = new Conversation();
            c.setUserId(userId);       //  클라이언트 전달값 대신 서버가 설정
            convs.save(c);
            convId = c.getId();
        } else {
            ensureOwner(convId, userId); //  소유권 확인
        }

        bot.handleUserMessage(convId, userId, req.prompt()); //  변경된 시그니처
        return new ChatPostRes(convId);
    }

    /** 2) SSE 스트림 구독 — 사용자별 채널로 분리 */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam String convId,
                             Authentication auth,
                             HttpServletResponse response) {
        String userId = auth.getName(); // 토큰에서 사용자
        ensureOwner(convId, userId);    // 본인 대화만 구독 가능

        // 한글 깨짐 방지/버퍼링 방지
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Type", "text/event-stream;charset=UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");

        return sse.subscribe(convId, userId); // 변경된 시그니처
    }

    /** 3) 히스토리 조회(무한스크롤: 최신→과거) — 본인 것만 */
    @GetMapping("/{convId}/messages")
    public List<ChatMessageDto> history(
            @PathVariable String convId,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(defaultValue = "50") int limit,
            Authentication auth
    ) {
        ensureOwner(convId, auth.getName());
        List<Message> list = (beforeId != null)
                ? messages.findByConvIdAndIdLessThanOrderByIdDesc(convId, beforeId, PageRequest.of(0, limit))
                : messages.findByConvIdOrderByIdDesc(convId, PageRequest.of(0, limit));

        return list.stream().map(m ->
                new ChatMessageDto(m.getId(), m.getConvId(), m.getRole().name(), m.getContent(), m.getCreatedAt())
        ).collect(Collectors.toList());
    }

    /** 4) 해당 날짜의 대화 조회 — 본인 것만 */
    @GetMapping("/{convId}/messages/by-date")
    public List<ChatMessageDto> historyByDate(
            @PathVariable String convId,
            @RequestParam String date, // yyyy-MM-dd
            @RequestParam(defaultValue = "Asia/Seoul") String zone,
            Authentication auth
    ) {
        ensureOwner(convId, auth.getName());
        LocalDate ld = LocalDate.parse(date);
        Instant start = ld.atStartOfDay(ZoneId.of(zone)).toInstant();
        Instant end = ld.plusDays(1).atStartOfDay(ZoneId.of(zone)).toInstant();

        return messages.findByConvIdAndCreatedAtBetweenOrderByCreatedAtAsc(convId, start, end)
                .stream().map(m ->
                        new ChatMessageDto(m.getId(), m.getConvId(), m.getRole().name(), m.getContent(), m.getCreatedAt())
                ).collect(Collectors.toList());
    }

    /** (옵션) 전체 대화(오래된→최신) — 본인 것만 */
    @GetMapping("/{convId}/messages/all")
    public List<ChatMessageDto> all(@PathVariable String convId, Authentication auth) {
        ensureOwner(convId, auth.getName());
        return messages.findByConvIdOrderByCreatedAtAsc(convId).stream().map(m ->
                new ChatMessageDto(m.getId(), m.getConvId(), m.getRole().name(), m.getContent(), m.getCreatedAt())
        ).collect(Collectors.toList());
    }

    // --- keep-alive ping 자동화(변경 없음) ---
    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 15000, initialDelay = 5000)
    public void keepAlive() { sse.pingAll(); }

    /** 5) 동기 디버그 엔드포인트 — JWT 사용자 사용 */
    @PostMapping("/debug-sync")
    public java.util.Map<String, Object> debugSync(@RequestBody java.util.Map<String, Object> body,
                                                   Authentication auth) {
        String userId = auth.getName();                          // 토큰에서 사용자
        String convId = body.get("convId") == null ? "" : body.get("convId").toString();
        String prompt = body.get("prompt") == null ? "" : body.get("prompt").toString();

        if (convId.isBlank()) {
            Conversation c = new Conversation();
            c.setUserId(userId);                                  // 서버에서 지정
            convs.save(c);
            convId = c.getId();
        } else {
            ensureOwner(convId, userId);                          // 소유권 확인
        }

        String answer = bot.completeSync(convId, userId, prompt);  // 변경된 시그니처
        return java.util.Map.of("convId", convId, "answer", answer, "mode", "sync");
    }

    /* --- 소유권 체크 공통 함수 --- */
    private void ensureOwner(String convId, String userId) {
        Conversation c = convs.findById(convId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "conversation not found"));
        if (!userId.equals(c.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "not your conversation");
        }
    }
}