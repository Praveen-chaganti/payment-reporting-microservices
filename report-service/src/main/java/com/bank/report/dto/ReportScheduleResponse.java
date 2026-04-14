package com.bank.report.dto;

import java.time.Instant;

public record ReportScheduleResponse(
        Long id,
        Long templateId,
        String cronExpression,
        String timezone,
        String outputFormat,
        boolean activeFlag,
        Instant lastRunAt,
        Instant nextRunAt
) {
}
