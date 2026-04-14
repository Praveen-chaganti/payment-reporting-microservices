package com.bank.parser.engine.spi;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AchBatchDetailDraft {
    private String sourceFileId;
    private String batchNumber;
    private String serviceClassCode;
    private String companyName;
    private String companyDiscretionaryData;
    private String companyIdentification;
    private String standardEntryClassCode;
    private String companyEntryDescription;
    private String companyDescriptiveDate;
    private LocalDate effectiveEntryDate;
    private String settlementDateJulian;
    private String originatorStatusCode;
    private String originatingDfiIdentification;
    private BigDecimal batchControlTotalDebit;
    private BigDecimal batchControlTotalCredit;
    private Integer entryAddendaCount;
    private String messageAuthenticationCode;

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
}
