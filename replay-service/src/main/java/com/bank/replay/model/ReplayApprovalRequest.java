package com.bank.replay.model;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Table(name="replay_approval_request")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReplayApprovalRequest {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  private String dlqMessageId;
  private String sourceFileId;
  private String requestedBy;
  private String approver;
  private String targetParserVersion;
  private boolean dryRun;
  private String status;
  @Column(columnDefinition = "TEXT")
  private String diffSummaryJson;
  private Instant createdAt;
  private Instant decidedAt;
}
