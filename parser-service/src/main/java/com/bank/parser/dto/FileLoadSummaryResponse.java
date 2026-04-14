package com.bank.parser.dto;

import java.time.Instant;

public record FileLoadSummaryResponse(
        String sourceFileId,
        String latestStatus,
        long transactionCount,
        long errorCount,
        String latestParserVersion,
        Instant lastProcessedAt
) {
}
