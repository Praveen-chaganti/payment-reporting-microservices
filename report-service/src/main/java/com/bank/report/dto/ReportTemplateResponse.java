package com.bank.report.dto;

import java.time.Instant;
import java.util.List;

public record ReportTemplateResponse(
        Long id,
        String tenantId,
        String templateName,
        String reportType,
        String fileType,
        String outputFormat,
        String triggerMode,
        String timezone,
        boolean generateOnlyWhenDataAvailable,
        boolean activeFlag,
        List<TemplateAccountDto> accounts,
        List<TemplateRecipientDto> recipients,
        String createdBy,
        Instant createdAt,
        Instant updatedAt
) {
}
