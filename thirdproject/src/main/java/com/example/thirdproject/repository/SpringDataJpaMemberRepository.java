package com.example.thirdproject.repository;

import com.example.thirdproject.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataJpaMemberRepository extends JpaRepository<Member, Long>
{
    @Override
    Optional<Member> findByName(String name);
}
