package com.example.euljiqna.mypage;

import com.example.euljiqna.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter @Setter
public class Conversation {
    @Id @Column(length=36)
    private String id; // UUID 문자열

    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id", nullable=false)
    private User user;

    @Column(nullable=false, updatable=false)
    private Instant createdAt = Instant.now();
}
