package com.example.chatbot.chatbot;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/sse")
public class ChatStreamController {
    private final SseHub hub;

    public ChatStreamController(SseHub hub) {
        this.hub = hub;
    }

    @GetMapping(value = "/{convId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter connect(@PathVariable String convId, Authentication auth) {
        String userId = auth.getName();   // ✅ JWT 토큰에서 사용자 아이디 추출
        return hub.subscribe(convId, userId);
    }
}