package com.bank.parser.dto;

public record ParserExecutionResponse(
        Long fileId,
        String parserName,
        String parserVersion,
        String sourceFormat,
        int transactionCount,
        int errorCount,
        boolean dryRun,
        String requestedBy,
        String status
) {
}
