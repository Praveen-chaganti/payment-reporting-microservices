package com.bank.parser.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "rtp_payment_detail")
public class RtpPaymentDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_transaction_id", nullable = false)
    private PaymentTransaction paymentTransaction;
    @Column(name = "message_id")
    private String messageId;
    @Column(name = "end_to_end_id")
    private String endToEndId;
    @Column(name = "request_for_payment_id")
    private String requestForPaymentId;
    @Column(name = "debtor_name")
    private String debtorName;
    @Column(name = "debtor_account")
    private String debtorAccount;
    @Column(name = "creditor_name")
    private String creditorName;
    @Column(name = "creditor_account")
    private String creditorAccount;
    @Column(name = "remittance_information")
    private String remittanceInformation;
    @Column(name = "clearing_system_reference")
    private String clearingSystemReference;
    @Column(name = "settlement_method")
    private String settlementMethod;
    @Column(name = "message_status")
    private String messageStatus;
    @Column(name = "raw_message_json")
    private String rawMessageJson;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public PaymentTransaction getPaymentTransaction() { return paymentTransaction; }
    public void setPaymentTransaction(PaymentTransaction paymentTransaction) { this.paymentTransaction = paymentTransaction; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public String getEndToEndId() { return endToEndId; }
    public void setEndToEndId(String endToEndId) { this.endToEndId = endToEndId; }
    public String getRequestForPaymentId() { return requestForPaymentId; }
    public void setRequestForPaymentId(String requestForPaymentId) { this.requestForPaymentId = requestForPaymentId; }
    public String getDebtorName() { return debtorName; }
    public void setDebtorName(String debtorName) { this.debtorName = debtorName; }
    public String getDebtorAccount() { return debtorAccount; }
    public void setDebtorAccount(String debtorAccount) { this.debtorAccount = debtorAccount; }
    public String getCreditorName() { return creditorName; }
    public void setCreditorName(String creditorName) { this.creditorName = creditorName; }
    public String getCreditorAccount() { return creditorAccount; }
    public void setCreditorAccount(String creditorAccount) { this.creditorAccount = creditorAccount; }
    public String getRemittanceInformation() { return remittanceInformation; }
    public void setRemittanceInformation(String remittanceInformation) { this.remittanceInformation = remittanceInformation; }
    public String getClearingSystemReference() { return clearingSystemReference; }
    public void setClearingSystemReference(String clearingSystemReference) { this.clearingSystemReference = clearingSystemReference; }
    public String getSettlementMethod() { return settlementMethod; }
    public void setSettlementMethod(String settlementMethod) { this.settlementMethod = settlementMethod; }
    public String getMessageStatus() { return messageStatus; }
    public void setMessageStatus(String messageStatus) { this.messageStatus = messageStatus; }
    public String getRawMessageJson() { return rawMessageJson; }
    public void setRawMessageJson(String rawMessageJson) { this.rawMessageJson = rawMessageJson; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
