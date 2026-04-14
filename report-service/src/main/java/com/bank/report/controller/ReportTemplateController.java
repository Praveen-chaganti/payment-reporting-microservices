package com.bank.report.controller;

import com.bank.report.dto.ReportRunResponse;
import com.bank.report.dto.ReportScheduleRequest;
import com.bank.report.dto.ReportScheduleResponse;
import com.bank.report.dto.ReportTemplateRequest;
import com.bank.report.dto.ReportTemplateResponse;
import com.bank.report.security.UserContext;
import com.bank.report.service.ReportTemplateService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/report-templates")
public class ReportTemplateController {
    private final ReportTemplateService reportTemplateService;

    public ReportTemplateController(ReportTemplateService reportTemplateService) {
        this.reportTemplateService = reportTemplateService;
    }

    @GetMapping
    public List<ReportTemplateResponse> listTemplates() {
        return reportTemplateService.listTemplates();
    }

    @PostMapping
    public ReportTemplateResponse createTemplate(@RequestBody ReportTemplateRequest request, HttpServletRequest httpServletRequest) {
        return reportTemplateService.createTemplate(request, userContext(httpServletRequest));
    }

    @PutMapping("/{id}")
    public ReportTemplateResponse updateTemplate(@PathVariable Long id,
                                                 @RequestBody ReportTemplateRequest request,
                                                 HttpServletRequest httpServletRequest) {
        return reportTemplateService.updateTemplate(id, request, userContext(httpServletRequest));
    }

    @PatchMapping("/{id}/status")
    public ReportTemplateResponse setTemplateStatus(@PathVariable Long id, @RequestParam boolean active) {
        return reportTemplateService.setTemplateStatus(id, active);
    }

    @DeleteMapping("/{id}")
    public void deleteTemplate(@PathVariable Long id) {
        reportTemplateService.deleteTemplate(id);
    }

    @PostMapping("/{id}/run")
    public ReportRunResponse runTemplate(@PathVariable Long id, HttpServletRequest httpServletRequest) {
        return reportTemplateService.runTemplate(id, userContext(httpServletRequest), httpServletRequest.getHeader(HttpHeaders.AUTHORIZATION));
    }

    @GetMapping("/{id}/schedule")
    public ReportScheduleResponse getSchedule(@PathVariable Long id) {
        return reportTemplateService.getSchedule(id);
    }

    @PutMapping("/{id}/schedule")
    public ReportScheduleResponse saveSchedule(@PathVariable Long id, @RequestBody ReportScheduleRequest request) {
        return reportTemplateService.saveSchedule(id, request);
    }

    private UserContext userContext(HttpServletRequest httpServletRequest) {
        return (UserContext) httpServletRequest.getAttribute("userContext");
    }
}
