package com.bank.parser.repository;

import com.bank.parser.model.SourceFileError;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SourceFileErrorRepository extends JpaRepository<SourceFileError, Long> {
    List<SourceFileError> findBySourceFileId(String sourceFileId);
    void deleteBySourceFileId(String sourceFileId);
}
