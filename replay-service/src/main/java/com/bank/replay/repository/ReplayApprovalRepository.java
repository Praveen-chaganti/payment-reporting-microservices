package com.bank.replay.repository;
import com.bank.replay.model.ReplayApprovalRequest;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ReplayApprovalRepository extends JpaRepository<ReplayApprovalRequest, Long> {}
