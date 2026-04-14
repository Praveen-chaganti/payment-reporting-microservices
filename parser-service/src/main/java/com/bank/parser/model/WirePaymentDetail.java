package com.bank.parser.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "wire_payment_detail")
public class WirePaymentDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_transaction_id", nullable = false)
    private PaymentTransaction paymentTransaction;
    @Column(name = "wire_type")
    private String wireType;
    @Column(name = "message_id")
    private String messageId;
    @Column(name = "imad")
    private String imad;
    @Column(name = "omad")
    private String omad;
    @Column(name = "sender_bank_id")
    private String senderBankId;
    @Column(name = "receiver_bank_id")
    private String receiverBankId;
    @Column(name = "originator_name")
    private String originatorName;
    @Column(name = "originator_account")
    private String originatorAccount;
    @Column(name = "beneficiary_name")
    private String beneficiaryName;
    @Column(name = "beneficiary_account")
    private String beneficiaryAccount;
    @Column(name = "business_function_code")
    private String businessFunctionCode;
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
    public String getWireType() { return wireType; }
    public void setWireType(String wireType) { this.wireType = wireType; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public String getImad() { return imad; }
    public void setImad(String imad) { this.imad = imad; }
    public String getOmad() { return omad; }
    public void setOmad(String omad) { this.omad = omad; }
    public String getSenderBankId() { return senderBankId; }
    public void setSenderBankId(String senderBankId) { this.senderBankId = senderBankId; }
    public String getReceiverBankId() { return receiverBankId; }
    public void setReceiverBankId(String receiverBankId) { this.receiverBankId = receiverBankId; }
    public String getOriginatorName() { return originatorName; }
    public void setOriginatorName(String originatorName) { this.originatorName = originatorName; }
    public String getOriginatorAccount() { return originatorAccount; }
    public void setOriginatorAccount(String originatorAccount) { this.originatorAccount = originatorAccount; }
    public String getBeneficiaryName() { return beneficiaryName; }
    public void setBeneficiaryName(String beneficiaryName) { this.beneficiaryName = beneficiaryName; }
    public String getBeneficiaryAccount() { return beneficiaryAccount; }
    public void setBeneficiaryAccount(String beneficiaryAccount) { this.beneficiaryAccount = beneficiaryAccount; }
    public String getBusinessFunctionCode() { return businessFunctionCode; }
    public void setBusinessFunctionCode(String businessFunctionCode) { this.businessFunctionCode = businessFunctionCode; }
    public String getMessageStatus() { return messageStatus; }
    public void setMessageStatus(String messageStatus) { this.messageStatus = messageStatus; }
    public String getRawMessageJson() { return rawMessageJson; }
    public void setRawMessageJson(String rawMessageJson) { this.rawMessageJson = rawMessageJson; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
