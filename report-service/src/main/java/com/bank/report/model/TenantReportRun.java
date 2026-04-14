package com.bank.report.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "tenant_report_run")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantReportRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String tenantId;
    @jakarta.persistence.Column(name = "template_name")
    private String reportTemplateName;

    @jakarta.persistence.Column(name = "triggered_by")
    private String requestedBy;

    @jakarta.persistence.Column(name = "output_format")
    private String reportFormat;

    private String status;

    @jakarta.persistence.Column(name = "started_at")
    private Instant startedAt;

    @jakarta.persistence.Column(name = "completed_at")
    private Instant completedAt;
}
