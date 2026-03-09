package com.example.chatbot.chatbot;

import java.util.List;

public interface LlmClient {
    interface TokenHandler {
        void onToken(String tk);
        void onComplete();
        void onError(Exception e);
    }

    /** systemPrompt + context + userText를 바탕으로 토큰 스트리밍 */
    void stream(String systemPrompt, List<Message> context, String userText, TokenHandler handler);

    default String complete(String system, List<Message> ctx, String user) {
        StringBuilder out = new StringBuilder();
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.atomic.AtomicReference<RuntimeException> err = new java.util.concurrent.atomic.AtomicReference<>();

        stream(system, ctx, user, new TokenHandler() {
            @Override public void onToken(String tk) { out.append(tk); }
            @Override public void onComplete() { latch.countDown(); }
            @Override public void onError(Exception e) {
                err.set(new RuntimeException(e));
                latch.countDown();
            }
        });

        try {
            // 필요 시 타임아웃 조정(초)
            boolean ok = latch.await(120, java.util.concurrent.TimeUnit.SECONDS);
            if (!ok) throw new RuntimeException("LLM stream timeout");
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting LLM stream", ie);
        }
        if (err.get() != null) throw err.get();
        return out.toString();
    }
}