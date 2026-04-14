package com.bank.report.config;
import com.bank.report.security.JwtUserFilter; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration; import org.springframework.security.config.annotation.web.builders.HttpSecurity; import org.springframework.security.web.SecurityFilterChain; import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
@Configuration public class SecurityConfig {
  private final JwtUserFilter jwtUserFilter;
  public SecurityConfig(JwtUserFilter jwtUserFilter) { this.jwtUserFilter = jwtUserFilter; }
  @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(c -> c.disable())
        .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
        .authorizeHttpRequests(a -> a.anyRequest().permitAll())
        .httpBasic(httpBasic -> httpBasic.disable())
        .formLogin(form -> form.disable())
        .addFilterBefore(jwtUserFilter, BasicAuthenticationFilter.class);
    return http.build();
  }
}
