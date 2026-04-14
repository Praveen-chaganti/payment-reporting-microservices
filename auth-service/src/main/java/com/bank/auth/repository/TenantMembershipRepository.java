package com.bank.auth.repository;
import com.bank.auth.model.TenantMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TenantMembershipRepository extends JpaRepository<TenantMembership, Long> {
  List<TenantMembership> findByUsername(String username);
  boolean existsByUsernameAndTenantIdAndRoleName(String username, String tenantId, String roleName);
}
