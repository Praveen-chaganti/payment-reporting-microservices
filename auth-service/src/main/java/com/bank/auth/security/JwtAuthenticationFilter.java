package com.bank.auth.security;

import com.bank.shared.security.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private final JwtService jwtService;

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (header != null && header.startsWith("Bearer ")) {
      Claims claims = jwtService.parse(header.substring(7));
      @SuppressWarnings("unchecked")
      List<String> roles = claims.get("roles", List.class);
      var authorities = roles == null ? List.<SimpleGrantedAuthority>of() :
          roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
      var auth = new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities);
      SecurityContextHolder.getContext().setAuthentication(auth);
      request.setAttribute("jwtClaims", claims);
    }
    filterChain.doFilter(request, response);
  }
}
