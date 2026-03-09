package com.example.board.service;

import com.example.board.dto.PostRequestDto;
import com.example.board.entity.Post;
import com.example.board.entity.User;
import com.example.board.repository.PostRepository;
import com.example.board.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PostService {
    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public boolean createPost(PostRequestDto dto) {
        User user = userRepository.findByUsername(dto.getUsername()).orElse(null);
        if (user == null) return false;
        Post post = Post.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .user(user)
                .build();
        postRepository.save(post);
        return true;
    }
}
