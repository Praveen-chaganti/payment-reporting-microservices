package com.bank.parser.engine.spi;

import com.bank.parser.model.CanonicalTransaction;

public class RtpPaymentDetailDraft {
    private CanonicalTransaction transaction;
    private String messageId;
    private String endToEndId;
    private String requestForPaymentId;
    private String debtorName;
    private String debtorAccount;
    private String creditorName;
    private String creditorAccount;
    private String remittanceInformation;
    private String clearingSystemReference;
    private String settlementMethod;
    private String messageStatus;
    private String rawMessageJson;

    public CanonicalTransaction getTransaction() { return transaction; }
    public void setTransaction(CanonicalTransaction transaction) { this.transaction = transaction; }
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
}
