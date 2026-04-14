package com.bank.intake.repository;
import com.bank.intake.model.SourceFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface SourceFileRepository extends JpaRepository<SourceFile, Long> { Optional<SourceFile> findByFileHash(String fileHash); }
