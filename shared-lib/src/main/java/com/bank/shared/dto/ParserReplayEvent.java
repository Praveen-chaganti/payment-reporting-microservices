package com.bank.shared.dto;

import com.bank.shared.model.FileType;
import java.time.Instant;

public record ParserReplayEvent(
        Long fileId,
        String objectKey,
        String checksum,
        FileType declaredType,
        String parserVersion,
        boolean dryRun,
        String requestedBy,
        Instant requestedAt
) {}
