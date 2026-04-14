package com.bank.parser.model;

import java.math.BigDecimal;
import java.time.Instant;

public class CanonicalTransaction {
    private String sourceFileId;
    private String tenantId;
    private String batchId;
    private String railType;
    private String sourceFormat;
    private String accountNumber;
    private String referenceNumber;
    private String traceNumber;
    private String transactionCode;
    private String transactionDescription;
    private BigDecimal amount;
    private String currency;
    private String debitCreditFlag;
    private Instant effectiveDate;
    private Instant postingDate;
    private Instant valueDate;
    private String senderName;
    private String receiverName;
    private String status;
    private boolean exceptionFlag;
    private String rawPayloadJson;
    private String parserVersion;

    public PaymentTransaction toEntity() {
        PaymentTransaction tx = new PaymentTransaction();
        tx.setSourceFileId(sourceFileId);
        tx.setTenantId(tenantId == null ? "default" : tenantId);
        tx.setBatchId(batchId);
        tx.setRailType(railType == null ? "UNKNOWN" : railType);
        tx.setSourceFormat(sourceFormat == null ? "UNKNOWN" : sourceFormat);
        tx.setAccountNumber(accountNumber);
        tx.setReferenceNumber(referenceNumber);
        tx.setTraceNumber(traceNumber);
        tx.setTransactionCode(transactionCode);
        tx.setTransactionDescription(transactionDescription);
        tx.setAmount(amount);
        tx.setCurrency(currency == null ? "USD" : currency);
        tx.setDebitCreditFlag(debitCreditFlag);
        tx.setEffectiveDate(effectiveDate);
        tx.setPostingDate(postingDate);
        tx.setValueDate(valueDate);
        tx.setSenderName(senderName);
        tx.setReceiverName(receiverName);
        tx.setStatus(status == null ? "PARSED" : status);
        tx.setExceptionFlag(exceptionFlag);
        tx.setRawPayloadJson(rawPayloadJson);
        tx.setParserVersion(parserVersion);
        return tx;
    }

    public String getSourceFileId() { return sourceFileId; }
    public void setSourceFileId(String sourceFileId) { this.sourceFileId = sourceFileId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getBatchId() { return batchId; }
    public void setBatchId(String batchId) { this.batchId = batchId; }
    public String getRailType() { return railType; }
    public void setRailType(String railType) { this.railType = railType; }
    public String getSourceFormat() { return sourceFormat; }
    public void setSourceFormat(String sourceFormat) { this.sourceFormat = sourceFormat; }
    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
    public String getTraceNumber() { return traceNumber; }
    public void setTraceNumber(String traceNumber) { this.traceNumber = traceNumber; }
    public String getTransactionCode() { return transactionCode; }
    public void setTransactionCode(String transactionCode) { this.transactionCode = transactionCode; }
    public String getTransactionDescription() { return transactionDescription; }
    public void setTransactionDescription(String transactionDescription) { this.transactionDescription = transactionDescription; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getDebitCreditFlag() { return debitCreditFlag; }
    public void setDebitCreditFlag(String debitCreditFlag) { this.debitCreditFlag = debitCreditFlag; }
    public Instant getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(Instant effectiveDate) { this.effectiveDate = effectiveDate; }
    public Instant getPostingDate() { return postingDate; }
    public void setPostingDate(Instant postingDate) { this.postingDate = postingDate; }
    public Instant getValueDate() { return valueDate; }
    public void setValueDate(Instant valueDate) { this.valueDate = valueDate; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isExceptionFlag() { return exceptionFlag; }
    public void setExceptionFlag(boolean exceptionFlag) { this.exceptionFlag = exceptionFlag; }
    public String getRawPayloadJson() { return rawPayloadJson; }
    public void setRawPayloadJson(String rawPayloadJson) { this.rawPayloadJson = rawPayloadJson; }
    public String getParserVersion() { return parserVersion; }
    public void setParserVersion(String parserVersion) { this.parserVersion = parserVersion; }
}
