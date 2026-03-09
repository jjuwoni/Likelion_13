package com.nby1.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class EmailService
{
    @Autowired
    private JavaMailSender mailSender;

    public String createToken() {
        return UUID.randomUUID().toString();
    }

    public void sendVerificationLink(String toEmail, String token) {
        String link = "https://eulji-project5.netlify.app/verify?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setFrom("jw5159@naver.com");
        message.setSubject("이메일 인증 링크");
        message.setText("아래 링크를 클릭해서 이메일 인증을 완료하세요:\n\n" + link);

        mailSender.send(message);
    }
}
