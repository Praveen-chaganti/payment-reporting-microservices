package com.bank.shared.dto;

import java.time.Instant;

public record SourceFileErrorDto(
        Long id,
        String sourceFileId,
        Integer lineNumber,
        String sectionType,
        String errorCode,
        String errorMessage,
        String severity,
        String rawLine,
        Instant createdAt
) {
}
