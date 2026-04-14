package com.bank.shared.dto;
import com.bank.shared.model.FileType;
import java.time.Instant;
public record FileReceivedEvent(Long fileId, String objectKey, String checksum, FileType declaredType, Instant receivedAt) {}
