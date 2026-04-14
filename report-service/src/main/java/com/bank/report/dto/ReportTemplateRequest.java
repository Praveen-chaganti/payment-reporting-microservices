package com.bank.report.dto;

import java.util.List;

public record ReportTemplateRequest(
        String tenantId,
        String templateName,
        String reportType,
        String fileType,
        String outputFormat,
        String triggerMode,
        String timezone,
        Boolean generateOnlyWhenDataAvailable,
        Boolean activeFlag,
        List<TemplateAccountDto> accounts,
        List<TemplateRecipientDto> recipients
) {
}
