package com.bank.auth.service;

import com.bank.auth.model.AccountEntitlement;
import com.bank.auth.model.AppRole;
import com.bank.auth.model.AppUser;
import com.bank.auth.model.TenantMembership;
import com.bank.auth.repository.AccountEntitlementRepository;
import com.bank.auth.repository.AppRoleRepository;
import com.bank.auth.repository.AppUserRepository;
import com.bank.auth.repository.TenantMembershipRepository;
import com.bank.shared.dto.LoginRequest;
import com.bank.shared.dto.LoginResponse;
import com.bank.shared.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {
  private final AppUserRepository users;
  private final AppRoleRepository roles;
  private final AccountEntitlementRepository entitlements;
  private final TenantMembershipRepository tenantMemberships;
  private final PasswordEncoder encoder;
  private final JwtService jwtService;

  public LoginResponse login(LoginRequest request) {
    var user = users.findByUsername(request.username()).orElseThrow(() -> new RuntimeException("Invalid credentials"));
    if (!encoder.matches(request.password(), user.getPasswordHash())) throw new RuntimeException("Invalid credentials");
    var roleNames = user.getRoles().stream().map(AppRole::getRoleName).sorted().toList();
    var accounts = entitlements.findByUserId(user.getId()).stream().map(AccountEntitlement::getAccountNumber).distinct().sorted().toList();
    var token = jwtService.generate(user.getUsername(), roleNames, accounts);
    return new LoginResponse(token, user.getUsername(), roleNames);
  }

  public List<AppUser> listUsers() { return users.findAll(); }

  public AppUser createUser(String username, String rawPassword, boolean active, Set<String> roleNames) {
    if (users.findByUsername(username).isPresent()) throw new IllegalArgumentException("User already exists");
    Set<AppRole> resolvedRoles = roleNames.stream()
        .map(name -> roles.findByRoleName(name).orElseGet(() -> roles.save(AppRole.builder().roleName(name).build())))
        .collect(java.util.stream.Collectors.toSet());
    return users.save(AppUser.builder().username(username).passwordHash(encoder.encode(rawPassword)).active(active).roles(resolvedRoles).build());
  }

  public AccountEntitlement addEntitlement(String username, String accountNumber, boolean maskFullAccess) {
    AppUser user = users.findByUsername(username).orElseThrow(() -> new IllegalArgumentException("User not found"));
    if (entitlements.existsByUserIdAndAccountNumber(user.getId(), accountNumber)) {
      return entitlements.findByUserId(user.getId()).stream().filter(e -> accountNumber.equals(e.getAccountNumber())).findFirst().orElseThrow();
    }
    return entitlements.save(AccountEntitlement.builder().user(user).accountNumber(accountNumber).maskFullAccess(maskFullAccess).build());
  }

  public TenantMembership addTenantMembership(String username, String tenantId, String roleName) {
    if (users.findByUsername(username).isEmpty()) throw new IllegalArgumentException("User not found");
    if (tenantMemberships.existsByUsernameAndTenantIdAndRoleName(username, tenantId, roleName)) {
      return tenantMemberships.findByUsername(username).stream()
          .filter(t -> tenantId.equals(t.getTenantId()) && roleName.equals(t.getRoleName()))
          .findFirst().orElseThrow();
    }
    return tenantMemberships.save(TenantMembership.builder().username(username).tenantId(tenantId).roleName(roleName).build());
  }

  public List<String> getAccounts(String username) {
    AppUser user = users.findByUsername(username).orElseThrow(() -> new IllegalArgumentException("User not found"));
    return entitlements.findByUserId(user.getId()).stream().map(AccountEntitlement::getAccountNumber).distinct().sorted().toList();
  }

  public List<TenantMembership> getTenantMemberships(String username) {
    return tenantMemberships.findByUsername(username);
  }
}
