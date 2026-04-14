package com.bank.intake.model;
import jakarta.persistence.*; import java.time.Instant;
@Entity
@Table(name = "source_file")
public class SourceFile {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  private String fileName; private String fileType; private String sourceChannel; private String fileHash; private Long fileSize;
  private String uploadedBy; private Instant receivedAt; private String parserVersion; private String processingStatus; private Integer errorCount; private String rawStoragePath; private boolean duplicateFlag;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public String getFileName() { return fileName; }
  public void setFileName(String fileName) { this.fileName = fileName; }
  public String getFileType() { return fileType; }
  public void setFileType(String fileType) { this.fileType = fileType; }
  public String getSourceChannel() { return sourceChannel; }
  public void setSourceChannel(String sourceChannel) { this.sourceChannel = sourceChannel; }
  public String getFileHash() { return fileHash; }
  public void setFileHash(String fileHash) { this.fileHash = fileHash; }
  public Long getFileSize() { return fileSize; }
  public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
  public String getUploadedBy() { return uploadedBy; }
  public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
  public Instant getReceivedAt() { return receivedAt; }
  public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
  public String getParserVersion() { return parserVersion; }
  public void setParserVersion(String parserVersion) { this.parserVersion = parserVersion; }
  public String getProcessingStatus() { return processingStatus; }
  public void setProcessingStatus(String processingStatus) { this.processingStatus = processingStatus; }
  public Integer getErrorCount() { return errorCount; }
  public void setErrorCount(Integer errorCount) { this.errorCount = errorCount; }
  public String getRawStoragePath() { return rawStoragePath; }
  public void setRawStoragePath(String rawStoragePath) { this.rawStoragePath = rawStoragePath; }
  public boolean isDuplicateFlag() { return duplicateFlag; }
  public void setDuplicateFlag(boolean duplicateFlag) { this.duplicateFlag = duplicateFlag; }
}
