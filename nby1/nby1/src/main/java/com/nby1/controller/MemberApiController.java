package com.nby1.controller;

import com.nby1.dto.MemberFormStep1;
import com.nby1.dto.MemberFormStep2;
import com.nby1.entity.Member;
import com.nby1.service.EmailService;
import com.nby1.service.MemberService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members")
public class MemberApiController {

    private final MemberService memberService;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    public MemberApiController(MemberService memberService, EmailService emailService, PasswordEncoder passwordEncoder) {
        this.memberService = memberService;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/step1")
    public ResponseEntity<?> handleStep1(@RequestBody @Valid MemberFormStep1 form, BindingResult bindingResult, HttpSession session) {

        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body("Validation failed");
        }

        String emailRegex = "^[a-zA-Z0-9._%+-]+@g\\.eulji\\.ac\\.kr$";
        if (!form.getEmail().matches(emailRegex)) {
            return ResponseEntity.badRequest().body("이메일은 반드시 @g.eulji.ac.kr 도메인이어야 합니다.");
        }

        if (!form.getPassword().equals(form.getPasswordCheck())) {
            return ResponseEntity.badRequest().body("비밀번호가 일치하지 않습니다.");
        }

        if (memberService.existsByEmail(form.getEmail())) {
            return ResponseEntity.badRequest().body("이미 가입된 이메일입니다.");
        }

        String token = emailService.createToken();
        emailService.sendVerificationLink(form.getEmail(), token);

        String encodedPassword = passwordEncoder.encode(form.getPassword());

        Member member = new Member();
        member.setEmail(form.getEmail());
        member.setPassword(encodedPassword); // 암호화된 비밀번호 저장
        member.setVerificationToken(token);
        member.setEmailVerified(false);

        memberService.join(member);

        session.setAttribute("email", form.getEmail());

        return ResponseEntity.ok("이메일을 확인해주세요.");
    }

    @GetMapping("/verify")
    public ResponseEntity<?> verifyEmail(@RequestParam String token, HttpSession session) {
        String email = memberService.findEmailByToken(token);
        boolean verified = memberService.verifyEmailByToken(token);

        if (verified) {
            session.setAttribute("email", email);
            return ResponseEntity.ok("Verification success");
        } else {
            return ResponseEntity.badRequest().body("Verification failed");
        }
    }

    @PostMapping("/step2")
    public ResponseEntity<?> handleStep2(@RequestBody @Valid MemberFormStep2 form, HttpSession session) {
        String email = (String) session.getAttribute("email");

        Member member = memberService.findByEmail(email);

        if (member == null || !member.isEmailVerified()) {
            return ResponseEntity.badRequest().body("Email not verified");
        }

        member.setName(form.getName());
        member.setGender(form.getGender());
        member.setStudentNumber(form.getStudentNumber());
        member.setDepartment(form.getDepartment());

        memberService.update(member);

        return ResponseEntity.ok("Registration success");
    }
}
