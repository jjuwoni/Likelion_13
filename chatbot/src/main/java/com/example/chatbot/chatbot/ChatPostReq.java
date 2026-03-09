package com.example.chatbot.chatbot;

public record ChatPostReq(
        String convId,
        String userId,
        String prompt
) {}