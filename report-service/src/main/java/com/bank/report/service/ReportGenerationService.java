package com.bank.report.service;

import com.bank.report.dto.ReportGenerationRequest;
import com.bank.report.dto.ReportRunResponse;
import com.bank.report.model.ReportRun;
import com.bank.report.policy.ReportAccessPolicy;
import com.bank.report.repository.ReportRunRepository;
import com.bank.report.security.UserContext;
import com.bank.shared.model.ReportFormat;
import com.bank.shared.model.ReportType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ReportGenerationService {
    private final ReportDataService reportDataService;
    private final ReportRunRepository reportRunRepository;
    private final ReportStorageService reportStorageService;
    private final ReportAccessPolicy reportAccessPolicy;
    private final AccountMaskingService accountMaskingService;
    private final ReportAuditService reportAuditService;
    private final ReportPresentationService reportPresentationService;
    private final ObjectMapper objectMapper;

    public ReportGenerationService(ReportDataService reportDataService,
                                   ReportRunRepository reportRunRepository,
                                   ReportStorageService reportStorageService,
                                   ReportAccessPolicy reportAccessPolicy,
                                   AccountMaskingService accountMaskingService,
                                   ReportAuditService reportAuditService,
                                   ReportPresentationService reportPresentationService,
                                   ObjectMapper objectMapper) {
        this.reportDataService = reportDataService;
        this.reportRunRepository = reportRunRepository;
        this.reportStorageService = reportStorageService;
        this.reportAccessPolicy = reportAccessPolicy;
        this.accountMaskingService = accountMaskingService;
        this.reportAuditService = reportAuditService;
        this.reportPresentationService = reportPresentationService;
        this.objectMapper = objectMapper;
    }

    public ReportRunResponse generateReport(ReportGenerationRequest request, UserContext user) {
        return generateReport(request, user, null, 1L);
    }

    public ReportRunResponse generateTemplateReport(Long templateId, ReportGenerationRequest request, UserContext user, String authorizationHeader) {
        return generateReport(request, user, authorizationHeader, templateId);
    }

    public ReportRunResponse generateReport(ReportGenerationRequest request, UserContext user, String authorizationHeader, Long templateId) {
        Map<String, Object> filters = request.filters() == null ? Map.of() : request.filters();
        ReportType reportType = request.reportType();
        ReportFormat reportFormat = request.reportFormat();

        ReportRun run = new ReportRun();
        run.setReportTemplateId(templateId);
        run.setReportType(reportType.name());
        run.setRequestedBy(user == null ? "anonymous" : user.username());
        run.setFilterCriteriaJson(toJson(filters));
        run.setReportFormat(reportFormat.name());
        run.setStartedAt(Instant.now());
        run.setStatus("RUNNING");
        run = reportRunRepository.save(run);

        try {
            String sourceFileId = filters == null ? null : asString(filters.get("sourceFileId"));
            List<Map<String, Object>> rows = reportDataService.buildDataset(reportType, sourceFileId, authorizationHeader);
            List<Map<String, Object>> filteredRows = rows.stream()
                    .filter(row -> reportAccessPolicy.canAccessAccount(user, String.valueOf(row.get("accountNumber"))))
                    .toList();
            byte[] content = reportPresentationService.render(reportType, reportFormat, filteredRows, user, filters, run.getRequestedBy(), authorizationHeader);

            String path = reportStorageService.put("reports/report-run-" + run.getId() + "." + reportFormat.name().toLowerCase(), content);
            run.setOutputLocation(path);
            run.setCompletedAt(Instant.now());
            run.setStatus("SUCCESS");
            reportAuditService.log("REPORT_RUN", run.getRequestedBy(), "report_run", String.valueOf(run.getId()), null, "generated");
            return toResponse(reportRunRepository.save(run));
        } catch (Exception e) {
            run.setCompletedAt(Instant.now());
            run.setStatus("FAILED");
            run.setErrorMessage(e.getMessage());
            return toResponse(reportRunRepository.save(run));
        }
    }

    public List<ReportRunResponse> listReportRuns() {
        return reportRunRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private ReportRunResponse toResponse(ReportRun run) {
        return new ReportRunResponse(
                run.getId(),
                run.getReportTemplateId(),
                run.getReportType(),
                run.getRequestedBy(),
                run.getFilterCriteriaJson(),
                run.getReportFormat(),
                run.getOutputLocation(),
                run.getStartedAt(),
                run.getCompletedAt(),
                run.getStatus(),
                run.getErrorMessage()
        );
    }

    private String toJson(Map<String, Object> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return value.toString();
        }
    }
}
