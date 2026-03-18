package com.example.euljiqna.controller;

import com.example.euljiqna.dto.LoginRequest;
import com.example.euljiqna.dto.MeResponse;
import com.example.euljiqna.dto.SignupRequest;
import com.example.euljiqna.EmailPolicy;
import com.example.euljiqna.jwt.JwtUtil;
import com.example.euljiqna.user.User;
import com.example.euljiqna.user.UserRepo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserRepo users;
    private final JwtUtil jwt;
    private final EmailPolicy policy;

    @PostMapping("/signup")
    public Map<String,Object> signup(@Valid @RequestBody SignupRequest r) {
        if (!policy.isAllowed(r.email()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "허용되지 않은 이메일입니다. (@g.eulji.ac.kr)");

        users.findByEmail(r.email()).ifPresent(u -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 가입된 이메일입니다.");
        });

        var u = new User();
        u.setEmail(r.email());
        users.save(u);

        return Map.of("token", jwt.generate(u.getId(), u.getEmail()), "userId", u.getId());
    }

    @PostMapping("/login")
    public Map<String,Object> login(@Valid @RequestBody LoginRequest r) {
        var u = users.findByEmail(r.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "등록되지 않은 이메일"));
        return Map.of("token", jwt.generate(u.getId(), u.getEmail()), "userId", u.getId());
    }

    @GetMapping("/me")
    public MeResponse me(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            throw new RuntimeException("인증되지 않은 사용자입니다. 로그인 토큰을 확인하세요.");
        }

        var u = (User) auth.getPrincipal();
        return new MeResponse(
                u.getId(),
                u.getEmail(),
                u.getName(),       // null 가능
                u.getDepartment(), // null 가능
                u.getStudentId(),  // null 가능
                u.getEarnedCredits(), // null 가능
                u.getTotalCredits()
        );
    }
}