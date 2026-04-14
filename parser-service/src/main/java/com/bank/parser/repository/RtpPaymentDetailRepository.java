package com.bank.parser.repository;

import com.bank.parser.model.RtpPaymentDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RtpPaymentDetailRepository extends JpaRepository<RtpPaymentDetail, Long> {
    Optional<RtpPaymentDetail> findByPaymentTransactionId(Long paymentTransactionId);
    Optional<RtpPaymentDetail> findByMessageId(String messageId);
    void deleteByPaymentTransaction_SourceFileId(String sourceFileId);
}
