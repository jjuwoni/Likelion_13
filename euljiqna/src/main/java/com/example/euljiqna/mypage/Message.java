package com.example.euljiqna.mypage;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Getter @Setter
public class Message {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="conversation_id", nullable=false)
    private Conversation conversation;

    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private Role role;

    @Lob
    @Column(columnDefinition = "LONGTEXT", nullable = false)
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    private String content;

    @Column(nullable=false, updatable=false)
    private Instant createdAt = Instant.now();
}