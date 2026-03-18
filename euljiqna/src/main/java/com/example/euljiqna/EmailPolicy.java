package com.example.euljiqna;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/** 로컬파트(앞부분) 형식도 점검, 도메인은 g.eulji.ac.kr 고정 허용 */
@Component
public class EmailPolicy {
    // 로컬파트 기본 허용 문자 검증 (대소문자/숫자/._%+-) + 고정 도메인
    private static final Pattern P = Pattern.compile("^[A-Za-z0-9._%+-]+@g\\.eulji\\.ac\\.kr$", Pattern.CASE_INSENSITIVE);

    public boolean isAllowed(String email) {
        return email != null && P.matcher(email).matches();
    }
}
