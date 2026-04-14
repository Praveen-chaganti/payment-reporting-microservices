package com.bank.parser.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "ach_batch_detail")
public class AchBatchDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "source_file_id", nullable = false)
    private String sourceFileId;
    @Column(name = "batch_number", nullable = false)
    private String batchNumber;
    @Column(name = "service_class_code")
    private String serviceClassCode;
    @Column(name = "company_name")
    private String companyName;
    @Column(name = "company_discretionary_data")
    private String companyDiscretionaryData;
    @Column(name = "company_identification")
    private String companyIdentification;
    @Column(name = "standard_entry_class_code")
    private String standardEntryClassCode;
    @Column(name = "company_entry_description")
    private String companyEntryDescription;
    @Column(name = "company_descriptive_date")
    private String companyDescriptiveDate;
    @Column(name = "effective_entry_date")
    private LocalDate effectiveEntryDate;
    @Column(name = "settlement_date_julian")
    private String settlementDateJulian;
    @Column(name = "originator_status_code")
    private String originatorStatusCode;
    @Column(name = "originating_dfi_identification")
    private String originatingDfiIdentification;
    @Column(name = "batch_control_total_debit", precision = 18, scale = 2)
    private BigDecimal batchControlTotalDebit;
    @Column(name = "batch_control_total_credit", precision = 18, scale = 2)
    private BigDecimal batchControlTotalCredit;
    @Column(name = "entry_addenda_count")
    private Integer entryAddendaCount;
    @Column(name = "message_authentication_code")
    private String messageAuthenticationCode;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSourceFileId() { return sourceFileId; }
    public void setSourceFileId(String sourceFileId) { this.sourceFileId = sourceFileId; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
    public String getServiceClassCode() { return serviceClassCode; }
    public void setServiceClassCode(String serviceClassCode) { this.serviceClassCode = serviceClassCode; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getCompanyDiscretionaryData() { return companyDiscretionaryData; }
    public void setCompanyDiscretionaryData(String companyDiscretionaryData) { this.companyDiscretionaryData = companyDiscretionaryData; }
    public String getCompanyIdentification() { return companyIdentification; }
    public void setCompanyIdentification(String companyIdentification) { this.companyIdentification = companyIdentification; }
    public String getStandardEntryClassCode() { return standardEntryClassCode; }
    public void setStandardEntryClassCode(String standardEntryClassCode) { this.standardEntryClassCode = standardEntryClassCode; }
    public String getCompanyEntryDescription() { return companyEntryDescription; }
    public void setCompanyEntryDescription(String companyEntryDescription) { this.companyEntryDescription = companyEntryDescription; }
    public String getCompanyDescriptiveDate() { return companyDescriptiveDate; }
    public void setCompanyDescriptiveDate(String companyDescriptiveDate) { this.companyDescriptiveDate = companyDescriptiveDate; }
    public LocalDate getEffectiveEntryDate() { return effectiveEntryDate; }
    public void setEffectiveEntryDate(LocalDate effectiveEntryDate) { this.effectiveEntryDate = effectiveEntryDate; }
    public String getSettlementDateJulian() { return settlementDateJulian; }
    public void setSettlementDateJulian(String settlementDateJulian) { this.settlementDateJulian = settlementDateJulian; }
    public String getOriginatorStatusCode() { return originatorStatusCode; }
    public void setOriginatorStatusCode(String originatorStatusCode) { this.originatorStatusCode = originatorStatusCode; }
    public String getOriginatingDfiIdentification() { return originatingDfiIdentification; }
    public void setOriginatingDfiIdentification(String originatingDfiIdentification) { this.originatingDfiIdentification = originatingDfiIdentification; }
    public BigDecimal getBatchControlTotalDebit() { return batchControlTotalDebit; }
    public void setBatchControlTotalDebit(BigDecimal batchControlTotalDebit) { this.batchControlTotalDebit = batchControlTotalDebit; }
    public BigDecimal getBatchControlTotalCredit() { return batchControlTotalCredit; }
    public void setBatchControlTotalCredit(BigDecimal batchControlTotalCredit) { this.batchControlTotalCredit = batchControlTotalCredit; }
    public Integer getEntryAddendaCount() { return entryAddendaCount; }
    public void setEntryAddendaCount(Integer entryAddendaCount) { this.entryAddendaCount = entryAddendaCount; }
    public String getMessageAuthenticationCode() { return messageAuthenticationCode; }
    public void setMessageAuthenticationCode(String messageAuthenticationCode) { this.messageAuthenticationCode = messageAuthenticationCode; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
