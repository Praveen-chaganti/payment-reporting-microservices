package com.bank.replay.model;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Table(name="replay_audit")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReplayAudit {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  private String dlqMessageId;
  private String sourceFileId;
  private String requestedBy;
  private String approvedBy;
  private String oldParserVersion;
  private String newParserVersion;
  private String outcome;
  @Column(columnDefinition = "TEXT")
  private String replayResultJson;
  private Instant createdAt;
}
