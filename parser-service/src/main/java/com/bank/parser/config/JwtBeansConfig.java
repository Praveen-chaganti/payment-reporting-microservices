package com.bank.parser.config;

import com.bank.shared.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtBeansConfig {
    @Bean
    public JwtService jwtService(@Value("${app.security.jwt-secret:change-me-change-me-change-me-123456}") String secret) {
        return new JwtService(secret);
    }
}
