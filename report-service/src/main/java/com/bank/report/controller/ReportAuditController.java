package com.bank.report.controller;

import com.bank.report.dto.AuditLogResponse;
import com.bank.report.service.ReportAuditService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class ReportAuditController {
    private final ReportAuditService reportAuditService;

    public ReportAuditController(ReportAuditService reportAuditService) {
        this.reportAuditService = reportAuditService;
    }

    @GetMapping
    public List<AuditLogResponse> listAuditEvents() {
        return reportAuditService.listAuditEvents();
    }
}
