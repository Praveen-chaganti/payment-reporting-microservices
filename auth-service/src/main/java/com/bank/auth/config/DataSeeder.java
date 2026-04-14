package com.bank.auth.config;

import com.bank.auth.model.AccountEntitlement;
import com.bank.auth.model.AppRole;
import com.bank.auth.model.AppUser;
import com.bank.auth.model.TenantMembership;
import com.bank.auth.repository.AccountEntitlementRepository;
import com.bank.auth.repository.AppRoleRepository;
import com.bank.auth.repository.AppUserRepository;
import com.bank.auth.repository.TenantMembershipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
  private final AppUserRepository users;
  private final AppRoleRepository roles;
  private final AccountEntitlementRepository entitlements;
  private final TenantMembershipRepository tenantMemberships;
  private final PasswordEncoder encoder;

  @Override
  public void run(String... args) {
    AppRole adminRole = ensureRole("ADMIN");
    AppRole opsRole = ensureRole("OPERATIONS_USER");
    AppRole treasuryRole = ensureRole("TREASURY_USER");
    AppRole auditorRole = ensureRole("READ_ONLY_AUDITOR");

    AppUser admin = ensureUser("admin", "admin123", adminRole);
    AppUser ops = ensureUser("ops", "ops123", opsRole);
    AppUser treasury = ensureUser("treasury", "treasury123", treasuryRole);
    AppUser auditor = ensureUser("auditor", "auditor123", auditorRole);

    ensureEntitlement(admin, "*", true);
    ensureEntitlement(ops, "1234567890", false);
    ensureEntitlement(treasury, "1234567890", true);
    ensureEntitlement(treasury, "5556667777", true);
    ensureEntitlement(auditor, "1234567890", false);

    ensureTenantMembership(admin.getUsername(), "bank-demo", "ADMIN");
    ensureTenantMembership(ops.getUsername(), "bank-demo", "OPERATIONS_USER");
    ensureTenantMembership(treasury.getUsername(), "bank-demo", "TREASURY_USER");
    ensureTenantMembership(auditor.getUsername(), "bank-demo", "READ_ONLY_AUDITOR");
  }

  private AppRole ensureRole(String roleName) {
    return roles.findByRoleName(roleName)
        .orElseGet(() -> roles.save(AppRole.builder().roleName(roleName).build()));
  }

  private AppUser ensureUser(String username, String rawPassword, AppRole role) {
    return users.findByUsername(username).orElseGet(() ->
        users.save(AppUser.builder()
            .username(username)
            .passwordHash(encoder.encode(rawPassword))
            .active(true)
            .roles(Set.of(role))
            .build()));
  }

  private void ensureEntitlement(AppUser user, String accountNumber, boolean maskFullAccess) {
    if (!entitlements.existsByUserIdAndAccountNumber(user.getId(), accountNumber)) {
      entitlements.save(AccountEntitlement.builder()
          .user(user)
          .accountNumber(accountNumber)
          .maskFullAccess(maskFullAccess)
          .build());
    }
  }

  private void ensureTenantMembership(String username, String tenantId, String roleName) {
    if (!tenantMemberships.existsByUsernameAndTenantIdAndRoleName(username, tenantId, roleName)) {
      tenantMemberships.save(TenantMembership.builder().username(username).tenantId(tenantId).roleName(roleName).build());
    }
  }
}
