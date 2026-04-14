package com.bank.parser.engine.spi;

import com.bank.parser.model.CanonicalTransaction;

public class WirePaymentDetailDraft {
    private CanonicalTransaction transaction;
    private String wireType;
    private String messageId;
    private String imad;
    private String omad;
    private String senderBankId;
    private String receiverBankId;
    private String originatorName;
    private String originatorAccount;
    private String beneficiaryName;
    private String beneficiaryAccount;
    private String businessFunctionCode;
    private String messageStatus;
    private String rawMessageJson;

    public CanonicalTransaction getTransaction() { return transaction; }
    public void setTransaction(CanonicalTransaction transaction) { this.transaction = transaction; }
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
}
