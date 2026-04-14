package com.bank.parser.engine.spi;

import com.bank.parser.model.CanonicalTransaction;

public class AchAddendaRecordDraft {
    private CanonicalTransaction transaction;
    private String sourceFileId;
    private String batchNumber;
    private String addendaTypeCode;
    private Integer addendaSequenceNumber;
    private String entryDetailSequenceNumber;
    private String paymentRelatedInformation;
    private String rawRecord;

    public CanonicalTransaction getTransaction() { return transaction; }
    public void setTransaction(CanonicalTransaction transaction) { this.transaction = transaction; }
    public String getSourceFileId() { return sourceFileId; }
    public void setSourceFileId(String sourceFileId) { this.sourceFileId = sourceFileId; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
    public String getAddendaTypeCode() { return addendaTypeCode; }
    public void setAddendaTypeCode(String addendaTypeCode) { this.addendaTypeCode = addendaTypeCode; }
    public Integer getAddendaSequenceNumber() { return addendaSequenceNumber; }
    public void setAddendaSequenceNumber(Integer addendaSequenceNumber) { this.addendaSequenceNumber = addendaSequenceNumber; }
    public String getEntryDetailSequenceNumber() { return entryDetailSequenceNumber; }
    public void setEntryDetailSequenceNumber(String entryDetailSequenceNumber) { this.entryDetailSequenceNumber = entryDetailSequenceNumber; }
    public String getPaymentRelatedInformation() { return paymentRelatedInformation; }
    public void setPaymentRelatedInformation(String paymentRelatedInformation) { this.paymentRelatedInformation = paymentRelatedInformation; }
    public String getRawRecord() { return rawRecord; }
    public void setRawRecord(String rawRecord) { this.rawRecord = rawRecord; }
}
