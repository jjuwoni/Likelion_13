package com.example.thirdproject;


import com.example.thirdproject.repository.JdbcMemberRepository;
import com.example.thirdproject.repository.MemberRepository;
import com.example.thirdproject.repository.MemoryMemberRepository;
import com.example.thirdproject.service.MemberService;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class SpringConfig
{
    private final MemberRepository memberRepository;

    public SpringConfig(MemberRepository memberRepository)
    {
        this.memberRepository = memberRepository;
    }


    @Bean
    public MemberService memberService()
    {
        return new MemberService(memberRepository());
    }

    @Bean
    public MemberRepository memberRepository()
    {
      //  return new MemoryMemberRepository();
      //  return new JdbcMemberRepository(dataSource);
      //  return new JdbcMemberRepository(dataSource);
      //  return new JdbcMemberRepository(em);
    }
}
