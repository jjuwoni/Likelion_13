package com.example.euljiqna.mypage;

import java.time.Instant;

public record ConversationItem(
        String id,
        Instant createdAt
) {}
