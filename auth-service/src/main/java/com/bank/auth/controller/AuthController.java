package com.bank.auth.controller;

import com.bank.auth.model.AccountEntitlement;
import com.bank.auth.model.AppUser;
import com.bank.auth.model.TenantMembership;
import com.bank.auth.service.AuthService;
import com.bank.shared.dto.LoginRequest;
import com.bank.shared.dto.LoginResponse;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
  private final AuthService authService;

  @PostMapping("/login")
  public LoginResponse login(@RequestBody LoginRequest request) {
    return authService.login(request);
  }

  @GetMapping("/me")
  public Map<String, Object> me(Authentication authentication, HttpServletRequest request) {
    Claims claims = (Claims) request.getAttribute("jwtClaims");
    String username = authentication == null ? null : authentication.getName();
    return Map.of(
        "username", username == null ? "" : username,
        "roles", claims == null ? List.of() : claims.get("roles", List.class),
        "accounts", claims == null ? List.of() : claims.get("accounts", List.class),
        "tenantMemberships", username == null ? List.of() : authService.getTenantMemberships(username)
    );
  }

  @GetMapping("/admin/users")
  public List<AppUser> listUsers() {
    return authService.listUsers();
  }

  @PostMapping("/admin/users")
  public AppUser createUser(@RequestBody CreateUserRequest request) {
    return authService.createUser(request.username(), request.password(), request.active(), request.roles());
  }

  @PostMapping("/admin/users/{username}/entitlements")
  public AccountEntitlement addEntitlement(@PathVariable String username, @RequestBody AddEntitlementRequest request) {
    return authService.addEntitlement(username, request.accountNumber(), request.maskFullAccess());
  }

  @PostMapping("/admin/users/{username}/tenants")
  public TenantMembership addTenantMembership(@PathVariable String username, @RequestBody AddTenantMembershipRequest request) {
    return authService.addTenantMembership(username, request.tenantId(), request.roleName());
  }

  public record CreateUserRequest(@NotBlank String username, @NotBlank String password, boolean active, Set<String> roles) {}
  public record AddEntitlementRequest(@NotBlank String accountNumber, boolean maskFullAccess) {}
  public record AddTenantMembershipRequest(@NotBlank String tenantId, @NotBlank String roleName) {}
}
