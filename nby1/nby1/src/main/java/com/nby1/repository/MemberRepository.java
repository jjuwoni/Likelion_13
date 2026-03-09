package com.nby1.repository;

import com.nby1.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long>
{


//    Optional<Member> findByEmail(String email);
    Member findByEmail(String email);
    Member findByVerificationToken(String token);
    boolean existsByEmail(String email);


}
