package com.example.euljiqna.mypage;

import com.example.euljiqna.OllamaClient;
import com.example.euljiqna.dto.MessageDto;
import com.example.euljiqna.user.User;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ConversationRepo convs;
    private final MessageRepo msgs;
    private final OllamaClient ollama;

    /** 유저 메세지 저장 → LLM 호출 → 봇 메세지 저장 → 봇 응답 DTO 반환 */
    @Transactional
    public MessageDto sendAndReply(String convId, String text, User currentUser) {
        // 1) 대화방 조회 + 소유자 검증
        Conversation c = convs.findById(convId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!c.getUser().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        // 2) 유저 메세지 저장
        Message userMsg = new Message();
        userMsg.setConversation(c);
        userMsg.setRole(Role.USER);
        userMsg.setContent(text);
        userMsg.setCreatedAt(Instant.now());
        msgs.save(userMsg);

        // 3) LLM 호출 (옵션은 필요 시 조절)
        String reply;
        try {
            // 시스템 프롬프트: 항상 한국어로만 답하게 강제
            String systemPrompt = """
        당신은 한국어 상담봇입니다. 반드시 한국어로만 답변하세요.
        다른 언어(중국어/영어 등)는 사용하지 않습니다.
        답변은 2~4문장 내로 간결하고 정중하게 작성하세요.
        """;

            // 사용자 입력을 시스템 프롬프트 뒤에 붙여 모델에 전달
            String fullPrompt = systemPrompt + "\n\n사용자: " + text + "\n어시스턴트:";

            Map<String, Object> options = new HashMap<>();
            options.put("language", "ko");     // (Ollama가 인식 가능하면 한국어 힌트)
            options.put("temperature", 0.2);   // 랜덤성 낮춰 언어 흔들림 최소화
            options.put("top_p", 0.9);
            options.put("seed", 42);           // 재현성
            options.put("num_ctx", 4096);      // 컨텍스트 여유
            options.put("num_predict", 128);   // 너무 길지 않게

            reply = ollama.generate(fullPrompt, options);
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI 응답을 가져오지 못했습니다: " + e.getMessage(),
                    e
            );
        }

        // 4) 봇 메세지 저장
        Message botMsg = new Message();
        botMsg.setConversation(c);
        botMsg.setRole(Role.BOT);
        botMsg.setContent(reply);
        botMsg.setCreatedAt(Instant.now());
        msgs.save(botMsg);

        // 5) 클라이언트로는 봇 메세지 DTO만 반환 (필요하면 둘 다 반환 구조로 바꿔도 OK)
        return new MessageDto(
                botMsg.getId(),
                botMsg.getRole().name(),
                botMsg.getContent(),
                botMsg.getCreatedAt()
        );
    }
}