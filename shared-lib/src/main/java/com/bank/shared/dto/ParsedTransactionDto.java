package com.bank.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ParsedTransactionDto(
        Long id,
        String sourceFileId,
        String tenantId,
        String batchId,
        String railType,
        String sourceFormat,
        String accountNumber,
        String referenceNumber,
        String traceNumber,
        String transactionCode,
        String transactionDescription,
        BigDecimal amount,
        String currency,
        String debitCreditFlag,
        Instant effectiveDate,
        Instant postingDate,
        Instant valueDate,
        String senderName,
        String receiverName,
        String status,
        boolean exceptionFlag,
        String rawPayloadJson,
        String parserVersion,
        Instant createdAt
) {
}
