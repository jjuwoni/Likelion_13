package com.example.board.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class PostRequestDto {
    private String title;
    private String content;
    private String username; // 작성자
}
