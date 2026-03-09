package com.example.thirdproject.controller;

import com.example.thirdproject.dto.MemberForm;
import com.example.thirdproject.entity.Member;
import com.example.thirdproject.service.MemberService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

@Controller
public class MemberController
{

    private final MemberService memberService;

    @Autowired
    public MemberController(MemberService memberService)
    {
        this.memberService = memberService;
    }

    @GetMapping("/members/new")
    public String createForm() {
        return "members/createMemberForm"; // 회원 가입 폼 보여주기
    }

    @PostMapping("/members/new")
    public String create(@ModelAttribute MemberForm form)
    {
        Member member = new Member();
        member.setName(form.getName()); // 폼에서 입력한 이름 저장

        memberService.join(member); // 서비스 호출해서 회원 가입
        return "redirect:/"; // 홈화면으로 리다이렉트
    }

    @GetMapping("/members")
    public String list(Model model) {
        List<Member> members = memberService.findMembers();
        model.addAttribute("members", members);
        return "members/memberList"; // memberList.html로 데이터 넘겨줌
    }
}
