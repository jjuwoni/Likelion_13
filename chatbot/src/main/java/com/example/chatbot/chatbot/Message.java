package com.example.chatbot.chatbot;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(indexes = {
        @Index(name = "idx_conv_created", columnList = "convId, createdAt"),
        @Index(name = "idx_conv_id", columnList = "convId")
})
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String convId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role; // USER or BOT

    @Lob
    @Column(nullable = false)
    private String content;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public enum Role { USER, BOT }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConvId() { return convId; }
    public void setConvId(String convId) { this.convId = convId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}