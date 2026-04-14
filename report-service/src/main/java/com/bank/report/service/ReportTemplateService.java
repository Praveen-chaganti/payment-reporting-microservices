package com.bank.report.service;

import com.bank.report.dto.ReportGenerationRequest;
import com.bank.report.dto.ReportRunResponse;
import com.bank.report.dto.ReportScheduleRequest;
import com.bank.report.dto.ReportScheduleResponse;
import com.bank.report.dto.ReportTemplateRequest;
import com.bank.report.dto.ReportTemplateResponse;
import com.bank.report.dto.TemplateAccountDto;
import com.bank.report.dto.TemplateRecipientDto;
import com.bank.report.model.ReportSchedule;
import com.bank.report.model.ReportTemplate;
import com.bank.report.repository.ReportScheduleRepository;
import com.bank.report.repository.ReportTemplateRepository;
import com.bank.report.security.UserContext;
import com.bank.shared.model.ReportFormat;
import com.bank.shared.model.ReportType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.quartz.CronExpression;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.text.ParseException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReportTemplateService {
    private final ReportTemplateRepository reportTemplateRepository;
    private final ReportScheduleRepository reportScheduleRepository;
    private final ReportGenerationService reportGenerationService;
    private final ObjectMapper objectMapper;

    public ReportTemplateService(ReportTemplateRepository reportTemplateRepository,
                                 ReportScheduleRepository reportScheduleRepository,
                                 ReportGenerationService reportGenerationService,
                                 ObjectMapper objectMapper) {
        this.reportTemplateRepository = reportTemplateRepository;
        this.reportScheduleRepository = reportScheduleRepository;
        this.reportGenerationService = reportGenerationService;
        this.objectMapper = objectMapper;
    }

    public List<ReportTemplateResponse> listTemplates() {
        return reportTemplateRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    public ReportTemplateResponse createTemplate(ReportTemplateRequest request, UserContext userContext) {
        ReportTemplate template = new ReportTemplate();
        applyTemplate(template, request, userContext, true);
        return toResponse(reportTemplateRepository.save(template));
    }

    public ReportTemplateResponse updateTemplate(Long id, ReportTemplateRequest request, UserContext userContext) {
        ReportTemplate template = reportTemplateRepository.findById(id)
                .orElseThrow(() -> notFound("Template not found: " + id));
        applyTemplate(template, request, userContext, false);
        return toResponse(reportTemplateRepository.save(template));
    }

    public ReportTemplateResponse setTemplateStatus(Long id, boolean active) {
        ReportTemplate template = reportTemplateRepository.findById(id)
                .orElseThrow(() -> notFound("Template not found: " + id));
        template.setActive(active);
        return toResponse(reportTemplateRepository.save(template));
    }

    public void deleteTemplate(Long id) {
        if (!reportTemplateRepository.existsById(id)) {
            throw notFound("Template not found: " + id);
        }
        reportScheduleRepository.deleteByTemplateId(id);
        reportTemplateRepository.deleteById(id);
    }

    public ReportRunResponse runTemplate(Long id, UserContext userContext, String authorizationHeader) {
        ReportTemplate template = reportTemplateRepository.findById(id)
                .orElseThrow(() -> notFound("Template not found: " + id));

        JsonNode layout = readJson(template.getLayoutConfigurationJson());
        JsonNode filtersNode = readJson(template.getFilterConfigurationJson());
        ReportType reportType = mapReportType(template.getReportType());
        ReportFormat reportFormat = ReportFormat.valueOf(defaultText(layout.path("outputFormat").asText(null), "PDF").toUpperCase(Locale.ROOT));

        Map<String, Object> filters = new LinkedHashMap<>();
        JsonNode accountsNode = filtersNode.path("accounts");
        if (accountsNode.isArray() && !accountsNode.isEmpty()) {
            List<String> accounts = new ArrayList<>();
            accountsNode.forEach(account -> {
                String accountNumber = account.path("accountNumber").asText("");
                if (!accountNumber.isBlank()) {
                    accounts.add(accountNumber);
                }
            });
            if (!accounts.isEmpty()) {
                filters.put("accounts", accounts);
            }
        }

        return reportGenerationService.generateTemplateReport(
                id,
                new ReportGenerationRequest(reportType, reportFormat, filters),
                userContext,
                authorizationHeader
        );
    }

    public ReportScheduleResponse getSchedule(Long templateId) {
        ReportSchedule schedule = reportScheduleRepository.findByTemplateId(templateId)
                .orElseThrow(() -> notFound("Schedule not found for template: " + templateId));
        return toScheduleResponse(schedule);
    }

    public ReportScheduleResponse saveSchedule(Long templateId, ReportScheduleRequest request) {
        if (!reportTemplateRepository.existsById(templateId)) {
            throw notFound("Template not found: " + templateId);
        }

        ReportSchedule schedule = reportScheduleRepository.findByTemplateId(templateId).orElseGet(ReportSchedule::new);
        schedule.setTemplateId(templateId);
        schedule.setCronExpression(defaultText(request.cronExpression(), "0 0 18 * * *"));
        schedule.setTimezone(defaultText(request.timezone(), "America/New_York"));
        schedule.setRecipientConfigJson(defaultText(request.recipientConfigJson(), "{\"recipients\":[]}"));
        schedule.setOutputFormat(defaultText(request.outputFormat(), "PDF"));
        schedule.setActiveFlag(request.activeFlag() == null || request.activeFlag());
        schedule.setNextRunAt(nextRunAt(schedule.getCronExpression(), schedule.getTimezone(), schedule.getActiveFlag()));
        return toScheduleResponse(reportScheduleRepository.save(schedule));
    }

    public ReportScheduleResponse setScheduleStatus(Long scheduleId, boolean active) {
        ReportSchedule schedule = reportScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> notFound("Schedule not found: " + scheduleId));
        schedule.setActiveFlag(active);
        schedule.setNextRunAt(nextRunAt(schedule.getCronExpression(), schedule.getTimezone(), active));
        return toScheduleResponse(reportScheduleRepository.save(schedule));
    }

    private void applyTemplate(ReportTemplate template,
                               ReportTemplateRequest request,
                               UserContext userContext,
                               boolean creating) {
        JsonNode existingLayout = creating ? objectMapper.createObjectNode() : readJson(template.getLayoutConfigurationJson());
        template.setName(defaultText(request.templateName(), template.getName()));
        template.setReportType(defaultText(request.reportType(), defaultText(template.getReportType(), "TRANSACTION_DETAIL")));
        template.setLayoutConfigurationJson(writeJson(buildLayoutConfig(request, existingLayout)));
        template.setFilterConfigurationJson(writeJson(Map.of(
                "accounts", request.accounts() == null ? List.of() : request.accounts()
        )));
        template.setBrandingConfigurationJson(writeJson(Map.of(
                "recipients", request.recipients() == null ? List.of() : request.recipients()
        )));
        template.setVersion(creating ? 1 : defaultInt(template.getVersion(), 1) + 1);
        template.setActive(request.activeFlag() == null || request.activeFlag());
        if (creating) {
            template.setCreatedBy(userContext == null ? "ui" : userContext.username());
            template.setCreatedAt(Instant.now());
        }
    }

    private Map<String, Object> buildLayoutConfig(ReportTemplateRequest request, JsonNode existingLayout) {
        Map<String, Object> layout = new LinkedHashMap<>();
        layout.put("tenantId", defaultText(request.tenantId(), existingLayout.path("tenantId").asText("default")));
        layout.put("fileType", defaultText(request.fileType(), existingLayout.path("fileType").asText(defaultText(request.reportType(), "TRANSACTION_DETAIL"))));
        layout.put("outputFormat", defaultText(request.outputFormat(), existingLayout.path("outputFormat").asText("PDF")));
        layout.put("triggerMode", defaultText(request.triggerMode(), existingLayout.path("triggerMode").asText("MANUAL")));
        layout.put("timezone", defaultText(request.timezone(), existingLayout.path("timezone").asText("America/New_York")));
        layout.put(
                "generateOnlyWhenDataAvailable",
                request.generateOnlyWhenDataAvailable() == null
                        ? existingLayout.path("generateOnlyWhenDataAvailable").asBoolean(true)
                        : request.generateOnlyWhenDataAvailable()
        );
        return layout;
    }

    private ReportTemplateResponse toResponse(ReportTemplate template) {
        JsonNode layout = readJson(template.getLayoutConfigurationJson());
        JsonNode filters = readJson(template.getFilterConfigurationJson());
        JsonNode branding = readJson(template.getBrandingConfigurationJson());

        return new ReportTemplateResponse(
                template.getId(),
                defaultText(layout.path("tenantId").asText(null), "default"),
                defaultText(template.getName(), "Unnamed template"),
                defaultText(template.getReportType(), "TRANSACTION_DETAIL"),
                defaultText(layout.path("fileType").asText(null), defaultText(template.getReportType(), "TRANSACTION_DETAIL")),
                defaultText(layout.path("outputFormat").asText(null), "PDF"),
                defaultText(layout.path("triggerMode").asText(null), "MANUAL"),
                defaultText(layout.path("timezone").asText(null), "America/New_York"),
                layout.path("generateOnlyWhenDataAvailable").asBoolean(true),
                Boolean.TRUE.equals(template.getActive()),
                parseAccounts(filters.path("accounts")),
                parseRecipients(branding.path("recipients")),
                template.getCreatedBy(),
                template.getCreatedAt(),
                template.getCreatedAt()
        );
    }

    private ReportScheduleResponse toScheduleResponse(ReportSchedule schedule) {
        return new ReportScheduleResponse(
                schedule.getId(),
                schedule.getTemplateId(),
                schedule.getCronExpression(),
                schedule.getTimezone(),
                schedule.getOutputFormat(),
                Boolean.TRUE.equals(schedule.getActiveFlag()),
                schedule.getLastRunAt(),
                schedule.getNextRunAt()
        );
    }

    private List<TemplateAccountDto> parseAccounts(JsonNode accountsNode) {
        if (!accountsNode.isArray()) {
            return List.of();
        }
        List<TemplateAccountDto> accounts = new ArrayList<>();
        accountsNode.forEach(node -> accounts.add(new TemplateAccountDto(
                node.path("id").isNumber() ? node.path("id").asLong() : null,
                node.path("accountNumber").asText(""),
                node.path("accountName").asText(null),
                node.path("activeFlag").isMissingNode() ? Boolean.TRUE : node.path("activeFlag").asBoolean()
        )));
        return accounts;
    }

    private List<TemplateRecipientDto> parseRecipients(JsonNode recipientsNode) {
        if (!recipientsNode.isArray()) {
            return List.of();
        }
        List<TemplateRecipientDto> recipients = new ArrayList<>();
        recipientsNode.forEach(node -> recipients.add(new TemplateRecipientDto(
                node.path("id").isNumber() ? node.path("id").asLong() : null,
                node.path("email").asText(""),
                node.path("activeFlag").isMissingNode() ? Boolean.TRUE : node.path("activeFlag").asBoolean()
        )));
        return recipients;
    }

    private JsonNode readJson(String value) {
        if (value == null || value.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(value);
        } catch (JsonProcessingException e) {
            return objectMapper.createObjectNode();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to serialize template configuration", e);
        }
    }

    private Instant nextRunAt(String cronExpression, String timezone, boolean active) {
        if (!active) {
            return null;
        }
        try {
            CronExpression cron = new CronExpression(cronExpression);
            cron.setTimeZone(java.util.TimeZone.getTimeZone(ZoneId.of(defaultText(timezone, "America/New_York"))));
            Date next = cron.getNextValidTimeAfter(new Date());
            return next == null ? null : next.toInstant();
        } catch (ParseException | RuntimeException e) {
            return null;
        }
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private Integer defaultInt(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private ReportType mapReportType(String value) {
        String normalized = defaultText(value, "TRANSACTION_DETAIL").toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "FILE_SUMMARY", "OVERVIEW" -> ReportType.FILE_SUMMARY;
            case "BATCH_SUMMARY" -> ReportType.BATCH_SUMMARY;
            case "EXCEPTION_ERROR", "EXCEPTIONS" -> ReportType.EXCEPTION_ERROR;
            case "RECONCILIATION" -> ReportType.RECONCILIATION;
            case "SETTLEMENT" -> ReportType.SETTLEMENT;
            case "ACH", "WIRE", "BAI2", "ISO20022", "TRANSACTION_DETAIL" -> ReportType.TRANSACTION_DETAIL;
            default -> ReportType.TRANSACTION_DETAIL;
        };
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
