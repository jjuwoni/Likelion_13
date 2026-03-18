package com.example.euljiqna.dto;

public record MeResponse(
        Long id,
        String email,
        String name,
        String department,
        String studentId,
        Double earnedCredits,
        Double totalCredits
) {}