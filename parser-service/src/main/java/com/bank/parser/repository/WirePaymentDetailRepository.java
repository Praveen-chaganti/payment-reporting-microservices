package com.bank.parser.repository;

import com.bank.parser.model.WirePaymentDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WirePaymentDetailRepository extends JpaRepository<WirePaymentDetail, Long> {
    Optional<WirePaymentDetail> findByPaymentTransactionId(Long paymentTransactionId);
    Optional<WirePaymentDetail> findByMessageId(String messageId);
    void deleteByPaymentTransaction_SourceFileId(String sourceFileId);
}
