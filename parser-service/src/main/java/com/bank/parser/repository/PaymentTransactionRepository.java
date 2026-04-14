package com.bank.parser.repository;

import com.bank.parser.model.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    List<PaymentTransaction> findBySourceFileId(String sourceFileId);
    void deleteBySourceFileId(String sourceFileId);
}
