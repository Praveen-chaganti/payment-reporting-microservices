package com.bank.parser.engine.spi;

import com.bank.parser.model.CanonicalTransaction;
import java.util.ArrayList;
import java.util.List;

public class ParseResult {
    private final List<CanonicalTransaction> transactions = new ArrayList<>();
    private final List<ParseError> errors = new ArrayList<>();
    private final List<AchBatchDetailDraft> achBatchDetails = new ArrayList<>();
    private final List<AchAddendaRecordDraft> achAddendaRecords = new ArrayList<>();
    private final List<WirePaymentDetailDraft> wirePaymentDetails = new ArrayList<>();
    private final List<RtpPaymentDetailDraft> rtpPaymentDetails = new ArrayList<>();
    private String parserVersion;
    private String sourceFormat;

    public List<CanonicalTransaction> getTransactions() { return transactions; }
    public List<ParseError> getErrors() { return errors; }
    public List<AchBatchDetailDraft> getAchBatchDetails() { return achBatchDetails; }
    public List<AchAddendaRecordDraft> getAchAddendaRecords() { return achAddendaRecords; }
    public List<WirePaymentDetailDraft> getWirePaymentDetails() { return wirePaymentDetails; }
    public List<RtpPaymentDetailDraft> getRtpPaymentDetails() { return rtpPaymentDetails; }
    public String getParserVersion() { return parserVersion; }
    public void setParserVersion(String parserVersion) { this.parserVersion = parserVersion; }
    public String getSourceFormat() { return sourceFormat; }
    public void setSourceFormat(String sourceFormat) { this.sourceFormat = sourceFormat; }
    public void addTransaction(CanonicalTransaction tx) { this.transactions.add(tx); }
    public void addError(ParseError error) { this.errors.add(error); }
    public void addAchBatchDetail(AchBatchDetailDraft detail) { this.achBatchDetails.add(detail); }
    public void addAchAddendaRecord(AchAddendaRecordDraft addendaRecord) { this.achAddendaRecords.add(addendaRecord); }
    public void addWirePaymentDetail(WirePaymentDetailDraft detail) { this.wirePaymentDetails.add(detail); }
    public void addRtpPaymentDetail(RtpPaymentDetailDraft detail) { this.rtpPaymentDetails.add(detail); }
}
