package com.bank.report.controller;

import com.bank.report.dto.ReportGenerationRequest;
import com.bank.report.dto.ReportRunResponse;
import com.bank.report.model.ReportRun;
import com.bank.report.repository.ReportRunRepository;
import com.bank.report.security.UserContext;
import com.bank.report.service.ReportGenerationService;
import com.bank.report.service.ReportStorageService;
import com.bank.shared.model.ReportFormat;
import com.bank.shared.model.ReportType;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportRunController {
    private final ReportGenerationService reportGenerationService;
    private final ReportRunRepository reportRunRepository;
    private final ReportStorageService reportStorageService;

    public ReportRunController(ReportGenerationService reportGenerationService,
                               ReportRunRepository reportRunRepository,
                               ReportStorageService reportStorageService) {
        this.reportGenerationService = reportGenerationService;
        this.reportRunRepository = reportRunRepository;
        this.reportStorageService = reportStorageService;
    }

    @PostMapping("/run")
    public ReportRunResponse createReportRun(@RequestParam(defaultValue = "TRANSACTION_DETAIL") ReportType reportType,
                                     @RequestParam ReportFormat format,
                                     @RequestBody(required = false) Map<String, Object> filters,
                                     HttpServletRequest request) {
        return reportGenerationService.generateReport(
                new ReportGenerationRequest(
                        reportType,
                        format,
                        filters == null ? Map.of() : filters
                ),
                (UserContext) request.getAttribute("userContext"),
                request.getHeader(HttpHeaders.AUTHORIZATION),
                1L
        );
    }

    @GetMapping("/runs")
    public List<ReportRunResponse> listReportRuns() {
        return reportGenerationService.listReportRuns();
    }

    @GetMapping("/runs/{id}/file")
    public ResponseEntity<byte[]> getReportFile(@PathVariable Long id,
                                                @RequestParam(defaultValue = "attachment") String disposition) {
        ReportRun run = reportRunRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Report run not found: " + id));
        byte[] content = reportStorageService.get(run.getOutputLocation());
        String filename = filename(run);

        return ResponseEntity.ok()
                .contentType(contentType(run.getReportFormat()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.builder(disposition).filename(filename).build().toString())
                .body(content);
    }

    private String filename(ReportRun run) {
        String extension = run.getReportFormat() == null ? "bin" : run.getReportFormat().toLowerCase();
        return "report-run-" + run.getId() + "." + extension;
    }

    private MediaType contentType(String reportFormat) {
        if ("PDF".equalsIgnoreCase(reportFormat)) {
            return MediaType.APPLICATION_PDF;
        }
        if ("CSV".equalsIgnoreCase(reportFormat)) {
            return MediaType.parseMediaType("text/csv");
        }
        if ("TXT".equalsIgnoreCase(reportFormat)) {
            return MediaType.TEXT_PLAIN;
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
