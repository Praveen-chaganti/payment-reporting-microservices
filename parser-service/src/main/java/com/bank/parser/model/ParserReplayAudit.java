package com.bank.parser.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "parser_replay_audit")
public class ParserReplayAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "source_file_id", nullable = false)
    private String sourceFileId;
    @Column(name = "requested_by")
    private String requestedBy;
    @Column(name = "requested_parser_version")
    private String requestedParserVersion;
    @Column(name = "dry_run")
    private boolean dryRun;
    @Column(name = "status")
    private String status;
    @Column(name = "message", length = 4000)
    private String message;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSourceFileId() { return sourceFileId; }
    public void setSourceFileId(String sourceFileId) { this.sourceFileId = sourceFileId; }
    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }
    public String getRequestedParserVersion() { return requestedParserVersion; }
    public void setRequestedParserVersion(String requestedParserVersion) { this.requestedParserVersion = requestedParserVersion; }
    public boolean isDryRun() { return dryRun; }
    public void setDryRun(boolean dryRun) { this.dryRun = dryRun; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
