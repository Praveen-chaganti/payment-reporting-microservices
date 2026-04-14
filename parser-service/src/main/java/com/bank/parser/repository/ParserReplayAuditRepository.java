package com.bank.parser.repository;

import com.bank.parser.model.ParserReplayAudit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParserReplayAuditRepository extends JpaRepository<ParserReplayAudit, Long> {
    java.util.List<ParserReplayAudit> findBySourceFileIdOrderByCreatedAtDesc(String sourceFileId);
    void deleteBySourceFileId(String sourceFileId);
}
