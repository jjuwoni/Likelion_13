package com.example.chatbot.chatbot;


import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SseHub {

    /** topic = "chat:{convId}:{userId}" */
    private final Map<String, Set<SseEmitter>> subs = new ConcurrentHashMap<>();

    /** 사용자별 스트림 구독: 같은 convId라도 userId가 다르면 다른 채널 */
    public SseEmitter subscribe(String convId, String userId) {
        String topic = topic(convId, userId);
        SseEmitter em = new SseEmitter(0L); // 인프라 read_timeout은 프록시에서 설정
        subs.computeIfAbsent(topic, k -> ConcurrentHashMap.newKeySet()).add(em);

        em.onCompletion(() -> remove(topic, em));
        em.onTimeout(() -> remove(topic, em));
        em.onError(e -> remove(topic, em));

        // 선택: 초기 ready 신호
        trySend(em, "ready", "ok");
        return em;
    }

    /** 토큰 스트리밍 델타 전송 */
    public void sendDelta(String convId, String userId, String token) {
        broadcast(topic(convId, userId), "delta", token);
    }

    /** 응답 종료 신호 */
    public void sendDone(String convId, String userId) {
        broadcast(topic(convId, userId), "done", "[DONE]");
    }

    /** 에러 신호 */
    public void sendError(String convId, String userId, String msg) {
        broadcast(topic(convId, userId), "error", msg);
    }

    /** 개별 사용자 채널 핑 */
    public void sendPing(String convId, String userId) {
        broadcast(topic(convId, userId), "ping", "");
    }

    /** 모든 활성 topic에 핑 (운영 점검용) */
    public void pingAll() {
        for (String topic : new HashSet<>(subs.keySet())) {
            broadcast(topic, "ping", "");
        }
    }

    /* ---------------- 내부 헬퍼 ---------------- */

    private String topic(String convId, String userId) {
        return "chat:" + convId + ":" + userId;
    }

    private void broadcast(String topic, String name, String data) {
        Set<SseEmitter> set = subs.get(topic);
        if (set == null || set.isEmpty()) return;

        List<SseEmitter> dead = new ArrayList<>();
        for (SseEmitter em : set) {
            if (!trySend(em, name, data)) {
                dead.add(em);
            }
        }
        // dead 정리
        for (SseEmitter em : dead) {
            set.remove(em);
            try { em.complete(); } catch (Throwable ignored) {}
        }
        if (set.isEmpty()) subs.remove(topic);
    }

    private boolean trySend(SseEmitter em, String name, String data) {
        try {
            em.send(SseEmitter.event().name(name).data(data));
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private void remove(String topic, SseEmitter em) {
        Set<SseEmitter> set = subs.getOrDefault(topic, Collections.emptySet());
        set.remove(em);
        if (set.isEmpty()) subs.remove(topic);
    }
}
