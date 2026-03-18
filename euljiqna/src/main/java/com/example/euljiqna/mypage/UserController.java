package com.example.euljiqna.mypage;

import com.example.euljiqna.mypage.ProfileUpdateRequest;
import com.example.euljiqna.user.UserRepo;
import com.example.euljiqna.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
    private final UserRepo users;

    @PatchMapping("/me")
    public Map<String,Object> updateProfile(Authentication auth, @RequestBody ProfileUpdateRequest r) {
        var u = (User) auth.getPrincipal();
        if (r.name() != null)       u.setName(r.name());
        if (r.department() != null) u.setDepartment(r.department());
        if (r.studentId() != null)  u.setStudentId(r.studentId());

        if (r.earnedCredits() != null) {
            if (r.earnedCredits() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "earnedCredits must be >= 0");
            }
            u.setEarnedCredits(r.earnedCredits());
        }
        if (r.totalCredits() != null) {
            if (r.totalCredits() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "totalCredits must be >= 0");
            }
            u.setTotalCredits(r.totalCredits());
        }

        users.save(u);
        return Map.of("status","ok");
    }
}
