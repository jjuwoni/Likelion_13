package com.example.euljiqna.jwt;

import com.example.euljiqna.props.JwtProps;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;

@Component
@RequiredArgsConstructor
public class JwtUtil {
    private final JwtProps props;
    private Key key() { return Keys.hmacShaKeyFor(props.getSecret().getBytes(StandardCharsets.UTF_8)); }

    public String generate(Long userId, String email) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(email)                // subject = email
                .claim("uid", userId)             // uid 클레임
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusSeconds(props.getTtlSeconds())))
                .signWith(key(), SignatureAlgorithm.HS256)
                .compact();
    }

    public Jws<Claims> parse(String token) {
        return Jwts.parserBuilder().setSigningKey(key()).build().parseClaimsJws(token);
    }
}