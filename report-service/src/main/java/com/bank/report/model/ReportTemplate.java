package com.bank.report.model;

import jakarta.persistence.Column;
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
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "report_template")
public class ReportTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_name")
    private String name;

    @Column(name = "report_type")
    private String reportType;

    @Column(name = "layout_config_json", columnDefinition = "TEXT")
    private String layoutConfigurationJson;

    @Column(name = "filter_config_json", columnDefinition = "TEXT")
    private String filterConfigurationJson;

    @Column(name = "branding_config_json", columnDefinition = "TEXT")
    private String brandingConfigurationJson;

    private Integer version;

    @Column(name = "is_active")
    private Boolean active;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getReportType() {
        return reportType;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public String getLayoutConfigurationJson() {
        return layoutConfigurationJson;
    }

    public void setLayoutConfigurationJson(String layoutConfigurationJson) {
        this.layoutConfigurationJson = layoutConfigurationJson;
    }

    public String getFilterConfigurationJson() {
        return filterConfigurationJson;
    }

    public void setFilterConfigurationJson(String filterConfigurationJson) {
        this.filterConfigurationJson = filterConfigurationJson;
    }

    public String getBrandingConfigurationJson() {
        return brandingConfigurationJson;
    }

    public void setBrandingConfigurationJson(String brandingConfigurationJson) {
        this.brandingConfigurationJson = brandingConfigurationJson;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
