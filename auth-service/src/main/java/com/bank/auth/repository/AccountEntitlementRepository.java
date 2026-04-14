package com.bank.auth.repository;
import com.bank.auth.model.AccountEntitlement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AccountEntitlementRepository extends JpaRepository<AccountEntitlement, Long> {
  List<AccountEntitlement> findByUserId(Long userId);
  boolean existsByUserIdAndAccountNumber(Long userId, String accountNumber);
}
