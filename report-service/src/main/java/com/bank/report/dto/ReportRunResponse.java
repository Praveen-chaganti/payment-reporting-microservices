package com.bank.report.dto;

import java.time.Instant;

public record ReportRunResponse(
        Long id,
        Long reportTemplateId,
        String reportType,
        String requestedBy,
        String filterCriteriaJson,
        String reportFormat,
        String outputLocation,
        Instant startedAt,
        Instant completedAt,
        String status,
        String errorMessage
) {
}
