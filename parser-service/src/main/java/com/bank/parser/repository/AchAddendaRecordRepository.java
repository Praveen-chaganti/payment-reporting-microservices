package com.bank.parser.repository;

import com.bank.parser.model.AchAddendaRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AchAddendaRecordRepository extends JpaRepository<AchAddendaRecord, Long> {
    List<AchAddendaRecord> findBySourceFileId(String sourceFileId);
    List<AchAddendaRecord> findByPaymentTransactionId(Long paymentTransactionId);
    void deleteBySourceFileId(String sourceFileId);
}
