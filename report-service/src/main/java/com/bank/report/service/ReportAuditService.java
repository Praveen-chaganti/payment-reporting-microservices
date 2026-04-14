package com.bank.report.service;

import com.bank.report.dto.AuditLogResponse;
import com.bank.report.model.AuditLog;
import com.bank.report.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class ReportAuditService {
    private final AuditLogRepository auditLogRepository;

    public ReportAuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String eventType, String actor, String entityType, String entityId, String oldValue, String newValue) {
        AuditLog auditLog = new AuditLog();
        auditLog.setEventType(eventType);
        auditLog.setActor(actor);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setPreviousValueJson(oldValue);
        auditLog.setCurrentValueJson(newValue);
        auditLog.setCreatedAt(Instant.now());
        auditLogRepository.save(auditLog);
    }

    public List<AuditLogResponse> listAuditEvents() {
        return auditLogRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private AuditLogResponse toResponse(AuditLog auditLog) {
        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getEventType(),
                auditLog.getActor(),
                auditLog.getEntityType(),
                auditLog.getEntityId(),
                auditLog.getPreviousValueJson(),
                auditLog.getCurrentValueJson(),
                auditLog.getCreatedAt()
        );
    }
}
