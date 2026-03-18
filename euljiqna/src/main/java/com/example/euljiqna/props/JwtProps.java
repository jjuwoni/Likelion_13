package com.example.euljiqna.props;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
@Getter @Setter
public class JwtProps {
    private String secret;
    private long ttlSeconds = 3600;
}
