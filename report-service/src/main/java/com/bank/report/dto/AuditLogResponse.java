package com.bank.report.dto;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String eventType,
        String actor,
        String entityType,
        String entityId,
        String previousValueJson,
        String currentValueJson,
        Instant createdAt
) {
}
