package com.example.board.dto;

import com.example.board.entity.Post;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class PostResponseDto {
    private Long id;
    private String title;
    private String content;
    private String writer; // 작성자 이름
    private LocalDateTime createdAt;

    // 엔티티를 받아서 DTO로 변환하는 생성자
    public PostResponseDto(Post post) {
        this.id = post.getId();
        this.title = post.getTitle();
        this.content = post.getContent();
        this.writer = post.getUser().getUsername(); // 연관된 User 엔티티에서 username 추출
        this.createdAt = post.getCreatedAt(); // Post 엔티티에 createdAt 필드가 있다면
    }
}
