package com.bank.report.security;
import com.bank.shared.security.JwtService; import io.jsonwebtoken.Claims; import jakarta.servlet.*; import jakarta.servlet.http.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Component;
import java.io.IOException; import java.util.List;
@Component
public class JwtUserFilter extends GenericFilter {
  @Value("${app.auth.jwt-secret}") private String secret;
  @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
    HttpServletRequest http = (HttpServletRequest) request; String auth = http.getHeader("Authorization");
    if (auth != null && auth.startsWith("Bearer ")) {
      Claims claims = new JwtService(secret).parse(auth.substring(7));
      http.setAttribute("userContext", new UserContext(claims.getSubject(), claims.get("roles", List.class), claims.get("accounts", List.class)));
    }
    chain.doFilter(request, response);
  }
}
