package com.example.board.service;

import com.example.board.dto.UserJoinRequestDto;
import com.example.board.dto.UserLoginRequestDto;
import com.example.board.entity.User;
import com.example.board.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public boolean register(UserJoinRequestDto dto) {
        if (userRepository.findByUsername(dto.getUsername()).isPresent()) {
            return false;
        }
        User user = User.builder()
                .username(dto.getUsername())
                .password(dto.getPassword()) // 실제 서비스는 암호화 필요
                .build();
        userRepository.save(user);
        return true;
    }

    public boolean login(UserLoginRequestDto dto) {
        return userRepository.findByUsername(dto.getUsername())
                .filter(user -> user.getPassword().equals(dto.getPassword()))
                .isPresent();
    }
}
