package com.bank.parser.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payment_transaction")
public class PaymentTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "source_file_id", nullable = false)
    private String sourceFileId;
    @Column(name = "tenant_id", nullable = false)
    private String tenantId;
    @Column(name = "batch_id")
    private String batchId;
    @Column(name = "rail_type", nullable = false)
    private String railType;
    @Column(name = "source_format", nullable = false)
    private String sourceFormat;
    @Column(name = "account_number")
    private String accountNumber;
    @Column(name = "reference_number")
    private String referenceNumber;
    @Column(name = "trace_number")
    private String traceNumber;
    @Column(name = "transaction_code")
    private String transactionCode;
    @Column(name = "transaction_description")
    private String transactionDescription;
    @Column(name = "amount", precision = 18, scale = 2)
    private BigDecimal amount;
    @Column(name = "currency")
    private String currency;
    @Column(name = "debit_credit_flag")
    private String debitCreditFlag;
    @Column(name = "effective_date")
    private Instant effectiveDate;
    @Column(name = "posting_date")
    private Instant postingDate;
    @Column(name = "value_date")
    private Instant valueDate;
    @Column(name = "sender_name")
    private String senderName;
    @Column(name = "receiver_name")
    private String receiverName;
    @Column(name = "status")
    private String status;
    @Column(name = "exception_flag")
    private boolean exceptionFlag;
    @Column(name = "raw_payload_json")
    private String rawPayloadJson;
    @Column(name = "parser_version")
    private String parserVersion;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
