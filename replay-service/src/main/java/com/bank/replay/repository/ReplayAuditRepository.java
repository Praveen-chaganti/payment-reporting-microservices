package com.bank.replay.repository;
import com.bank.replay.model.ReplayAudit;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ReplayAuditRepository extends JpaRepository<ReplayAudit, Long> {}
