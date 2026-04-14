package com.bank.parser.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "ach_addenda_record")
public class AchAddendaRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_transaction_id", nullable = false)
    private PaymentTransaction paymentTransaction;
    @Column(name = "source_file_id", nullable = false)
    private String sourceFileId;
    @Column(name = "batch_number")
    private String batchNumber;
    @Column(name = "addenda_type_code")
    private String addendaTypeCode;
    @Column(name = "addenda_sequence_number")
    private Integer addendaSequenceNumber;
    @Column(name = "entry_detail_sequence_number")
    private String entryDetailSequenceNumber;
    @Column(name = "payment_related_information")
    private String paymentRelatedInformation;
    @Column(name = "raw_record")
    private String rawRecord;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public PaymentTransaction getPaymentTransaction() { return paymentTransaction; }
    public void setPaymentTransaction(PaymentTransaction paymentTransaction) { this.paymentTransaction = paymentTransaction; }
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
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
