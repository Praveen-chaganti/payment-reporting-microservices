package com.bank.report.controller;

import com.bank.report.dto.ReportScheduleResponse;
import com.bank.report.service.ReportTemplateService;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/report-schedules")
public class ReportScheduleController {
    private final ReportTemplateService reportTemplateService;

    public ReportScheduleController(ReportTemplateService reportTemplateService) {
        this.reportTemplateService = reportTemplateService;
    }

    @PatchMapping("/{id}/status")
    public ReportScheduleResponse setScheduleStatus(@PathVariable Long id, @RequestParam boolean active) {
        return reportTemplateService.setScheduleStatus(id, active);
    }
}
