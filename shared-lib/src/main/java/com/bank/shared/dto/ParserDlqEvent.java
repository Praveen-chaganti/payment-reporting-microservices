package com.bank.shared.dto;

import com.bank.shared.model.FileType;
import java.time.Instant;

public record ParserDlqEvent(
        Long fileId,
        String objectKey,
        String checksum,
        FileType declaredType,
        String parserVersion,
        String reason,
        String errorMessage,
        Instant failedAt
) {}
