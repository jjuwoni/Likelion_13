package com.example.board.controller;

import com.example.board.dto.UserJoinRequestDto;
import com.example.board.dto.UserLoginRequestDto;
import com.example.board.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @PostMapping("/register")
    public String register(@RequestBody UserJoinRequestDto dto) {
        boolean result = userService.register(dto);
        return result ? "회원가입 성공" : "이미 존재하는 아이디입니다.";
    }

    @PostMapping("/login")
    public String login(@RequestBody UserLoginRequestDto dto) {
        boolean result = userService.login(dto);
        return result ? "로그인 성공" : "로그인 실패";
    }
}
