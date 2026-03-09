package com.example.chatbot.chatbot;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class BotService {
    private final SseHub hub;
    private final MessageRepo messages;
    private final LlmClient llm; // LLM 클라이언트 주입

    public BotService(SseHub hub, MessageRepo messages, LlmClient llm) {
        this.hub = hub;
        this.messages = messages;
        this.llm = llm;
    }

    /** 1) 사용자 메시지 저장 후, LLM 스트리밍 시작(새 스레드로 비동기) */
    @Transactional
    public void handleUserMessage(String convId, String userId, String userText) {
        //  빈 프롬프트 가드
        if (userText == null || userText.isBlank()) {
            hub.sendError(convId, userId, "empty prompt");
            hub.sendDone(convId, userId);
            return;
        }

        // USER 저장
        Message m = new Message();
        m.setConvId(convId);
        m.setRole(Message.Role.USER);
        m.setContent(userText);
        messages.save(m);

        // 컨텍스트 & 시스템 프롬프트
        List<Message> context = lastN(convId, 20);
        String systemPrompt = systemKo();

        // LLM 스트리밍은 요청 스레드를 막지 않도록 새 스레드로 처리
        new Thread(() -> streamWithLlm(convId, userId, systemPrompt, context, userText)).start();
    }

    /** 2) LLM 스트림 호출 + 토큰 중계 + BOT 저장 */
    private void streamWithLlm(String convId, String userId, String systemPrompt, List<Message> context, String userText) {
        StringBuilder botBuf = new StringBuilder();
        // ✅ 중복 종료 방지 플래그
        AtomicBoolean finished = new AtomicBoolean(false);

        try {
            llm.stream(systemPrompt, context, userText, new LlmClient.TokenHandler() {
                @Override public void onToken(String tk) {
                    botBuf.append(tk);
                    // ✅ 토큰 중계 안정화
                    try {
                        hub.sendDelta(convId, userId, tk);
                    } catch (Exception deltaEx) {
                        // 중계 실패는 스트림 전체 중단 사유가 아님: 에러로 알리고 계속
                        hub.sendError(convId, userId, "delta send failed: " + deltaEx.getMessage());
                    }
                }
                @Override public void onComplete() {
                    if (finished.compareAndSet(false, true)) {
                        saveBot(convId, userId, botBuf); // BOT 저장
                        hub.sendDone(convId, userId);    // 스트림 종료
                    }
                }
                @Override public void onError(Exception e) {
                    hub.sendError(convId, userId, e.getMessage());
                    if (finished.compareAndSet(false, true)) {
                        if (botBuf.length() > 0) saveBot(convId, userId, botBuf); // 부분 답변이라도 저장
                        hub.sendDone(convId, userId); // 종료 보장
                    }
                }
            });
        } catch (Exception e) {
            hub.sendError(convId, userId, e.getMessage());
            if (finished.compareAndSet(false, true)) {
                if (botBuf.length() > 0) saveBot(convId, userId, botBuf);
                hub.sendDone(convId, userId);
            }
        }
    }

    /** 3) 동기 디버그용: 즉시 완료까지 대기하고 결과 반환 */
    @Transactional
    public String completeSync(String convId, String userId, String userText) {
        // ✅ 빈 프롬프트 가드(동기 모드도 동일 정책)
        if (userText == null || userText.isBlank()) return "";

        // USER 저장
        Message um = new Message();
        um.setConvId(convId);
        um.setRole(Message.Role.USER);
        um.setContent(userText);
        messages.save(um);

        // 컨텍스트 & 시스템 프롬프트
        List<Message> context = lastN(convId, 20);
        String answer = llm.complete(systemKo(), context, userText);

        // BOT 저장
        saveBot(convId, userId, answer);
        return answer;
    }

    // ===== helpers (중복 최소화) =====
    private List<Message> lastN(String convId, int n) {
        List<Message> all = messages.findByConvIdOrderByCreatedAtAsc(convId);
        return all.size() > n ? all.subList(all.size() - n, all.size()) : all;
    }

    private String systemKo() {
        return "너는 반드시 한국어(ko-KR)로만 대답한다. "
                + "답변은 2~3문장, 존댓말. 의학적 판단은 피하고 필요시 전문의 상담을 권장한다.";
    }

    private void saveBot(String convId, String userId, CharSequence content) {
        Message b = new Message();
        b.setConvId(convId);
        b.setRole(Message.Role.BOT);
        b.setContent(content.toString());
        messages.save(b);
    }
}
