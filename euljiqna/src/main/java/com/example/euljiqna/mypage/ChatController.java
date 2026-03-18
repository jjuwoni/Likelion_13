package com.example.euljiqna.mypage;

import com.example.euljiqna.dto.MessageDto;
import com.example.euljiqna.user.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ConversationRepo convs;
    private final MessageRepo msgs;
    private final ChatService chatService;

    /** 새 대화 시작 */
    @PostMapping("/start")
    public Map<String,String> start(Authentication auth) {
        var u = (User) auth.getPrincipal();
        var c = new Conversation();
        c.setId(UUID.randomUUID().toString());
        c.setUser(u);
        convs.save(c);
        return Map.of("convId", c.getId());
    }

    /** 내 대화방 목록 */
    @GetMapping("/conversations")
    public List<ConversationItem> myConversations(Authentication auth) {
        var u = (User) auth.getPrincipal();
        return convs.findByUserIdOrderByCreatedAtDesc(u.getId()).stream()
                .map(c -> new ConversationItem(c.getId(), c.getCreatedAt()))
                .toList();
    }

    /** 메시지 전송 + LLM 응답 */
    public record SendRequest(String text) {}

    @PostMapping(
            value = "/{convId}/send",
            consumes = "application/json;charset=UTF-8",
            produces = "application/json;charset=UTF-8"
    )
    public MessageDto send(@PathVariable String convId,
                           @RequestBody SendRequest req,
                           Authentication auth) {
        var u = (User) auth.getPrincipal();
        log.debug("User {} is sending message to conv {}", u.getEmail(), convId);

        var c = convs.findById(convId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!c.getUser().getId().equals(u.getId())) {
            log.warn("Forbidden: user {} tried to access conv {} owned by {}",
                    u.getId(), convId, c.getUser().getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (req == null || req.text() == null || req.text().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "text는 비어 있을 수 없습니다.");
        }

        // 실제 저장/LLM호출/저장은 서비스에서 트랜잭션으로 처리
        return chatService.sendAndReply(convId, req.text(), u);
    }

    /** 날짜별 메시지 조회 (YYYY-MM-DD, Asia/Seoul) */
    @GetMapping("/{convId}/messages/by-date")
    public List<MessageDto> byDate(@PathVariable String convId, @RequestParam String date, Authentication auth) {
        var u = (User) auth.getPrincipal();
        var c = convs.findById(convId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!c.getUser().getId().equals(u.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);

        ZoneId zone = ZoneId.of("Asia/Seoul");
        Instant start = LocalDate.parse(date).atStartOfDay(zone).toInstant();
        Instant end   = LocalDate.parse(date).plusDays(1).atStartOfDay(zone).toInstant();

        return msgs.findByConvBetween(convId, start, end).stream()
                .map(m -> new MessageDto(
                        m.getId(),
                        m.getRole().name(),
                        m.getContent(),
                        m.getCreatedAt()
                ))
                .toList();
    }
}
