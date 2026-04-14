package com.bank.auth.config;

import com.bank.shared.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtBeansConfig {
  @Bean
  JwtService jwtService(@Value("${app.jwt-secret:replace-with-long-secret-replace-with-long-secret}") String secret) {
    return new JwtService(secret);
  }
}
