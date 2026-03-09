package com.example.chatbot.chatbot;

import java.time.Instant;

public record ChatMessageDto(
        Long id, String convId, String role, String content, Instant createdAt
) { }