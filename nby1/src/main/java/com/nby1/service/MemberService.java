package com.nby1.service;

import com.nby1.entity.Member;
import com.nby1.repository.MemberRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void join(Member member) {
        member.setPassword(passwordEncoder.encode(member.getPassword()));
        memberRepository.save(member);
    }

    @Transactional
    public boolean verifyEmailByToken(String token) {
        Member member = memberRepository.findByVerificationToken(token);
        if (member != null) {
            member.setEmailVerified(true);
            member.setVerificationToken(null); // 사용한 토큰은 폐기!
            memberRepository.save(member);
            return true;
        }
        return false;
    }

    @Transactional(readOnly = true)
    public Member findByEmail(String email) {
        return memberRepository.findByEmail(email);
    }

    @Transactional(readOnly = true)
    public boolean isEmailVerified(String email) {
        Member member = memberRepository.findByEmail(email);
        return member != null && member.isEmailVerified();
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return memberRepository.existsByEmail(email);
    }


    @Transactional
    public void update(Member member) {
        memberRepository.save(member);
    }

    @Transactional(readOnly = true)
    public String findEmailByToken(String token) {
        Member member = memberRepository.findByVerificationToken(token);
        if (member != null) {
            return member.getEmail();
        } else {
            return null;
        }
    }


}