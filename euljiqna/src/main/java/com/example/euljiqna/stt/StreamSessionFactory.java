package com.example.euljiqna.stt;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

@Component
public class StreamSessionFactory {
    public SttSession create(WebSocketSession ws) { return new SttSession(ws); }
}
