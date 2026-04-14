package com.bank.parser.repository;

import com.bank.parser.model.AchBatchDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AchBatchDetailRepository extends JpaRepository<AchBatchDetail, Long> {
    List<AchBatchDetail> findBySourceFileId(String sourceFileId);
    Optional<AchBatchDetail> findBySourceFileIdAndBatchNumber(String sourceFileId, String batchNumber);
    void deleteBySourceFileId(String sourceFileId);
}
