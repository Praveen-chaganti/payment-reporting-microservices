package com.bank.intake.service;

import com.bank.intake.model.SourceFile;
import com.bank.intake.repository.SourceFileRepository;
import com.bank.shared.dto.FileReceivedEvent;
import com.bank.shared.model.FileType;
import com.bank.shared.model.ProcessingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import static com.bank.intake.config.KafkaConfig.FILES_RECEIVED_TOPIC;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class IntakeService {
  private static final Logger log = LoggerFactory.getLogger(IntakeService.class);

  private final SourceFileRepository repo;
  private final ChecksumService checksumService;
  private final ObjectStorageService storage;
  private final KafkaTemplate<String, FileReceivedEvent> kafkaTemplate;

  public IntakeService(SourceFileRepository repo,
                       ChecksumService checksumService,
                       ObjectStorageService storage,
                       KafkaTemplate<String, FileReceivedEvent> kafkaTemplate) {
    this.repo = repo;
    this.checksumService = checksumService;
    this.storage = storage;
    this.kafkaTemplate = kafkaTemplate;
  }

  public SourceFile upload(MultipartFile file, String channel, String username, String requestedType) {
    try {
      byte[] bytes = file.getBytes();
      String checksum = checksumService.sha256(bytes);
      SourceFile existing = repo.findByFileHash(checksum).orElse(null);
      if (existing != null) {
        return duplicateResponse(existing);
      }

      FileType type = resolveType(file.getOriginalFilename(), requestedType);
      String key = "raw/" + UUID.randomUUID() + "_" + file.getOriginalFilename();
      String path = storage.putRaw(key, bytes);

      SourceFile sourceFile = new SourceFile();
      sourceFile.setFileName(file.getOriginalFilename());
      sourceFile.setFileType(type.name());
      sourceFile.setSourceChannel(channel);
      sourceFile.setFileHash(checksum);
      sourceFile.setFileSize(file.getSize());
      sourceFile.setUploadedBy(username);
      sourceFile.setReceivedAt(Instant.now());
      sourceFile.setParserVersion("v1");
      sourceFile.setProcessingStatus(ProcessingStatus.RECEIVED.name());
      sourceFile.setErrorCount(0);
      sourceFile.setRawStoragePath(path);
      sourceFile.setDuplicateFlag(false);

      SourceFile saved = repo.save(sourceFile);

      try {
        kafkaTemplate.send(FILES_RECEIVED_TOPIC,
                new FileReceivedEvent(saved.getId(), key, checksum, type, saved.getReceivedAt()))
            .whenComplete((result, kafkaError) -> {
              if (kafkaError != null) {
                log.warn("Uploaded file {} but failed to publish intake event asynchronously", saved.getId(), kafkaError);
              }
            });
      } catch (Exception kafkaError) {
        log.warn("Uploaded file {} but failed to publish intake event", saved.getId(), kafkaError);
      }
      return saved;
    } catch (Exception e) {
      throw new RuntimeException("Upload failed", e);
    }
  }

  public byte[] getRawFileContent(Long fileId) {
    SourceFile sourceFile = repo.findById(fileId)
        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Source file not found"));
    String rawStoragePath = sourceFile.getRawStoragePath();
    if (rawStoragePath == null || rawStoragePath.isBlank()) {
        throw new ResponseStatusException(NOT_FOUND, "Raw file content not available");
    }
    try {
      return storage.get(rawStoragePath);
    } catch (Exception ex) {
      throw new ResponseStatusException(NOT_FOUND, "Raw file content not available", ex);
    }
  }

  private FileType resolveType(String originalFilename, String requestedType) {
    if (requestedType != null && !requestedType.isBlank()) {
      try {
        return FileType.valueOf(requestedType.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ignored) {
      }
    }
    return detect(originalFilename);
  }

  private FileType detect(String name) {
    String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
    if (n.endsWith(".ach") || n.endsWith(".nacha")) return FileType.NACHA;
    if (n.endsWith(".bai") || n.endsWith(".bai2")) return FileType.BAI2;
    if (n.endsWith(".wire.json")) return FileType.WIRE;
    if (n.endsWith(".rtp.json")) return FileType.RTP;
    if (n.endsWith(".xml")) return FileType.ISO20022;
    return FileType.UNKNOWN;
  }

  private SourceFile duplicateResponse(SourceFile existing) {
    SourceFile response = new SourceFile();
    response.setId(existing.getId());
    response.setFileName(existing.getFileName());
    response.setFileType(existing.getFileType());
    response.setSourceChannel(existing.getSourceChannel());
    response.setFileHash(existing.getFileHash());
    response.setFileSize(existing.getFileSize());
    response.setUploadedBy(existing.getUploadedBy());
    response.setReceivedAt(existing.getReceivedAt());
    response.setParserVersion(existing.getParserVersion());
    response.setProcessingStatus(existing.getProcessingStatus());
    response.setErrorCount(existing.getErrorCount());
    response.setRawStoragePath(existing.getRawStoragePath());
    response.setDuplicateFlag(true);
    return response;
  }
}
