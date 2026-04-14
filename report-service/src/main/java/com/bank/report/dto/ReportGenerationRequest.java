package com.bank.report.dto;

import com.bank.shared.model.ReportFormat;
import com.bank.shared.model.ReportType;

import java.util.Map;

public record ReportGenerationRequest(
        ReportType reportType,
        ReportFormat reportFormat,
        Map<String, Object> filters
) {
}
