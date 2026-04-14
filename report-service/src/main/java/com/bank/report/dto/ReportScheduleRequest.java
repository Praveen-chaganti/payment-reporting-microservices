package com.bank.report.dto;

public record ReportScheduleRequest(
        String cronExpression,
        String timezone,
        String recipientConfigJson,
        String outputFormat,
        Boolean activeFlag
) {
}
