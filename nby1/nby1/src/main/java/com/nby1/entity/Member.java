package com.nby1.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Member
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    private String name;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    private String gender;

    private String studentNumber;

    private String department;

    @Column(nullable = true)
    private String verificationToken;  // 이메일 인증용 토큰

    @Column(nullable = false)
    private boolean isEmailVerified = false;  // 이메일 인증 여부

}
