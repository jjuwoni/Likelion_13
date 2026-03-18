package com.example.euljiqna.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name="users", uniqueConstraints=@UniqueConstraint(columnNames="email"))
@Getter @Setter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false, length=254)
    private String email;           // 로그인/회원가입은 이메일만

    // 마이페이지에서 나중에 자유롭게 추가/수정
    @Column(length=20)  private String name;
    @Column(length=100) private String department;
    @Column(length=20)  private String studentId;

    @Column
    private Double earnedCredits;   // 이수 학점

    @Column
    private Double totalCredits;   // 총 이수 필요 학점

    @Column(nullable=false, updatable=false)
    private Instant createdAt = Instant.now();
}
