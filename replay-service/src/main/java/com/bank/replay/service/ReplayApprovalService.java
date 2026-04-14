package com.bank.replay.service;
import com.bank.replay.model.ReplayApprovalRequest;
import com.bank.replay.model.ReplayAudit;
import com.bank.replay.repository.ReplayApprovalRepository;
import com.bank.replay.repository.ReplayAuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;
@Service
@RequiredArgsConstructor
public class ReplayApprovalService {
  private final ReplayApprovalRepository approvalRepository;
  private final ReplayAuditRepository auditRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;
  public ReplayApprovalRequest submit(ReplayApprovalRequest req) {
    req.setStatus("PENDING_APPROVAL");
    req.setCreatedAt(Instant.now());
    return approvalRepository.save(req);
  }
  public void approve(Long id, String approver) {
    ReplayApprovalRequest req = approvalRepository.findById(id).orElseThrow();
    req.setStatus("APPROVED"); req.setApprover(approver); req.setDecidedAt(Instant.now()); approvalRepository.save(req);
    kafkaTemplate.send("payments.replay", req.getDlqMessageId(), req.getTargetParserVersion());
    auditRepository.save(ReplayAudit.builder().dlqMessageId(req.getDlqMessageId()).sourceFileId(req.getSourceFileId())
      .requestedBy(req.getRequestedBy()).approvedBy(approver).newParserVersion(req.getTargetParserVersion())
      .outcome("APPROVED_FOR_REPLAY").createdAt(Instant.now()).replayResultJson(req.getDiffSummaryJson()).build());
  }
  public void reject(Long id, String approver) {
    ReplayApprovalRequest req = approvalRepository.findById(id).orElseThrow();
    req.setStatus("REJECTED"); req.setApprover(approver); req.setDecidedAt(Instant.now()); approvalRepository.save(req);
  }
  public List<ReplayApprovalRequest> list(){ return approvalRepository.findAll(); }
}
