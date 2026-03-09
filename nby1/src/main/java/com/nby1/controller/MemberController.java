package com.nby1.controller;

import com.nby1.dto.MemberFormStep1;
import com.nby1.dto.MemberFormStep2;
import com.nby1.entity.Member;
import com.nby1.service.EmailService;
import com.nby1.service.MemberService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class MemberController {

    private final MemberService memberService;
    private final EmailService emailService;

    public MemberController(MemberService memberService, EmailService emailService) {
        this.memberService = memberService;
        this.emailService = emailService;
    }

    @GetMapping("/members/step1")
    public String step1Form(Model model) {
        model.addAttribute("memberFormStep1", new MemberFormStep1());
        return "members/step1Form";
    }

    @PostMapping("/members/step1")
    public String handleStep1(@Valid MemberFormStep1 form, BindingResult bindingResult, HttpSession session, Model model) {

        // 1️⃣ @NotBlank, @NotNull, @Size 이런 거에서 오류가 있으면 여기서 처리됨
        if (bindingResult.hasErrors()) {
            return "members/step1Form"; // 다시 입력폼으로 돌려보냄
        }

        String emailRegex = "^[a-zA-Z0-9._%+-]+@g\\.eulji\\.ac\\.kr$";
        if (!form.getEmail().matches(emailRegex)) {
            model.addAttribute("error", "이메일은 반드시 @g.eulji.ac.kr 도메인이어야 합니다.");
            return "members/step1Form"; // 다시 입력폼으로 돌려보냄
        }

        if (!form.getPassword().equals(form.getPasswordCheck())) {
            model.addAttribute("error", "비밀번호가 일치하지 않습니다.");
            return "members/step1Form";
        }

        // 랜덤 토큰 생성
        String token = emailService.createToken();

        // 메일 발송
        emailService.sendVerificationLink(form.getEmail(), token);

        // DB에 임시 저장 (인증 상태 false)
        Member member = new Member();
        member.setEmail(form.getEmail());
        member.setPassword(form.getPassword());
        member.setVerificationToken(token);
        member.setEmailVerified(false);

        memberService.join(member);

        // 세션에 이메일 저장
        session.setAttribute("email", form.getEmail());

        return "members/checkYourEmail"; // 메일 확인 안내 페이지
    }

    @GetMapping("/members/verify")
    public String verifyEmail(@RequestParam String token, HttpSession session) {
        String email = memberService.findEmailByToken(token); // 토큰으로 이메일 찾아오기
        boolean verified = memberService.verifyEmailByToken(token);
        if (verified) {
            session.setAttribute("email", email);
            return "redirect:/members/step2"; // 인증 성공
        } else {
            return "members/verifyFailed"; // 인증 실패
        }
    }

    @GetMapping("/members/step2")
    public String step2Form(Model model, HttpSession session) {
        String email = (String) session.getAttribute("email");
        if (!memberService.isEmailVerified(email)) {
            return "members/verifyRequired"; // 인증 안 됐으면 차단
        }
        model.addAttribute("memberFormStep2", new MemberFormStep2());
        return "members/step2Form";
    }

    @PostMapping("/members/step2")
    public String handleStep2(MemberFormStep2 form, HttpSession session) {
        String email = (String) session.getAttribute("email");

        Member member = memberService.findByEmail(email);

        if (member == null || !member.isEmailVerified()) {
            return "members/verifyRequired";
        }

        member.setName(form.getName());
        member.setGender(form.getGender());
        member.setStudentNumber(form.getStudentNumber());
        member.setDepartment(form.getDepartment());

        memberService.update(member);

        return "redirect:/members/success";
    }

    @GetMapping("/members/success")
    public String successPage() {
        return "members/success";
    }
}