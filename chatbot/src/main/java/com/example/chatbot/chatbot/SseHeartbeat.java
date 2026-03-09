package com.example.chatbot.chatbot;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SseHeartbeat {

    private final SseHub sseHub;

    public SseHeartbeat(SseHub sseHub) {
        this.sseHub = sseHub;
    }

    // 30초마다 모든 구독자에게 ping 이벤트 전송
    // (환경변수/설정으로 조정 가능하게 프로퍼티도 지원)
    @Scheduled(fixedRateString = "${chat.sse.ping-interval-ms:30000}")
    public void pingAll() {
        sseHub.pingAll();
    }
}