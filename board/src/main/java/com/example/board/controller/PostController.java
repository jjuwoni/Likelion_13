package com.example.board.controller;

import com.example.board.dto.PostRequestDto;
import com.example.board.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
public class PostController {
    private final PostService postService;

    @PostMapping
    public String createPost(@RequestBody PostRequestDto dto) {
        boolean result = postService.createPost(dto);
        return result ? "게시글 작성 성공" : "작성자 정보가 올바르지 않습니다.";
    }
}
