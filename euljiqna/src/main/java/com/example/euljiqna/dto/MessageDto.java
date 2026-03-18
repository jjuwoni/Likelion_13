package com.example.euljiqna.dto;

import java.time.Instant;

public record MessageDto(
        Long id,
        String role,        // user / assistant 등
        String text,
        Instant createdAt
) {}
