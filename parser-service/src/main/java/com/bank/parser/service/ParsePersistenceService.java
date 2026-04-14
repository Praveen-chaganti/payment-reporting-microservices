package com.bank.parser.service;

import com.bank.parser.model.AchAddendaRecord;
import com.bank.parser.model.AchBatchDetail;
import com.bank.parser.model.CanonicalTransaction;
import com.bank.parser.model.ParserReplayAudit;
import com.bank.parser.model.PaymentTransaction;
import com.bank.parser.model.RtpPaymentDetail;
import com.bank.parser.model.SourceFileError;
import com.bank.parser.model.WirePaymentDetail;
import com.bank.parser.engine.spi.AchAddendaRecordDraft;
import com.bank.parser.engine.spi.AchBatchDetailDraft;
import com.bank.parser.engine.spi.ParseResult;
import com.bank.parser.engine.spi.RtpPaymentDetailDraft;
import com.bank.parser.engine.spi.WirePaymentDetailDraft;
import com.bank.parser.repository.AchAddendaRecordRepository;
import com.bank.parser.repository.AchBatchDetailRepository;
import com.bank.parser.repository.ParserReplayAuditRepository;
import com.bank.parser.repository.PaymentTransactionRepository;
import com.bank.parser.repository.RtpPaymentDetailRepository;
import com.bank.parser.repository.SourceFileErrorRepository;
import com.bank.parser.repository.WirePaymentDetailRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.IdentityHashMap;
import java.util.Map;

@Service
public class ParsePersistenceService {
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final SourceFileErrorRepository sourceFileErrorRepository;
    private final ParserReplayAuditRepository parserReplayAuditRepository;
    private final AchBatchDetailRepository achBatchDetailRepository;
    private final AchAddendaRecordRepository achAddendaRecordRepository;
    private final WirePaymentDetailRepository wirePaymentDetailRepository;
    private final RtpPaymentDetailRepository rtpPaymentDetailRepository;

    public ParsePersistenceService(PaymentTransactionRepository paymentTransactionRepository,
                                   SourceFileErrorRepository sourceFileErrorRepository,
                                   ParserReplayAuditRepository parserReplayAuditRepository,
                                   AchBatchDetailRepository achBatchDetailRepository,
                                   AchAddendaRecordRepository achAddendaRecordRepository,
                                   WirePaymentDetailRepository wirePaymentDetailRepository,
                                   RtpPaymentDetailRepository rtpPaymentDetailRepository) {
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.sourceFileErrorRepository = sourceFileErrorRepository;
        this.parserReplayAuditRepository = parserReplayAuditRepository;
        this.achBatchDetailRepository = achBatchDetailRepository;
        this.achAddendaRecordRepository = achAddendaRecordRepository;
        this.wirePaymentDetailRepository = wirePaymentDetailRepository;
        this.rtpPaymentDetailRepository = rtpPaymentDetailRepository;
    }

    @Transactional
    public void persistResult(String sourceFileId, ParseResult result, boolean dryRun) {
        if (!dryRun) {
            clearExistingSourceFileData(sourceFileId);
            Map<CanonicalTransaction, PaymentTransaction> persistedTransactions = persistTransactions(result);
            sourceFileErrorRepository.saveAll(result.getErrors().stream().map(error -> {
                SourceFileError entity = new SourceFileError();
                entity.setSourceFileId(sourceFileId);
                entity.setLineNumber(error.getLineNumber());
                entity.setSectionType(error.getSectionType());
                entity.setErrorCode(error.getErrorCode());
                entity.setErrorMessage(error.getErrorMessage());
                entity.setSeverity(error.getSeverity());
                entity.setRawLine(error.getRawLine());
                return entity;
            }).toList());
            achBatchDetailRepository.saveAll(result.getAchBatchDetails().stream().map(this::toAchBatchDetail).toList());
            achAddendaRecordRepository.saveAll(result.getAchAddendaRecords().stream()
                    .map(draft -> toAchAddendaRecord(draft, persistedTransactions))
                    .toList());
            wirePaymentDetailRepository.saveAll(result.getWirePaymentDetails().stream()
                    .map(draft -> toWirePaymentDetail(draft, persistedTransactions))
                    .toList());
            rtpPaymentDetailRepository.saveAll(result.getRtpPaymentDetails().stream()
                    .map(draft -> toRtpPaymentDetail(draft, persistedTransactions))
                    .toList());
        }
    }

    private void clearExistingSourceFileData(String sourceFileId) {
        rtpPaymentDetailRepository.deleteByPaymentTransaction_SourceFileId(sourceFileId);
        wirePaymentDetailRepository.deleteByPaymentTransaction_SourceFileId(sourceFileId);
        achAddendaRecordRepository.deleteBySourceFileId(sourceFileId);
        achBatchDetailRepository.deleteBySourceFileId(sourceFileId);
        sourceFileErrorRepository.deleteBySourceFileId(sourceFileId);
        paymentTransactionRepository.deleteBySourceFileId(sourceFileId);
    }

    private Map<CanonicalTransaction, PaymentTransaction> persistTransactions(ParseResult result) {
        Map<CanonicalTransaction, PaymentTransaction> persisted = new IdentityHashMap<>();
        for (CanonicalTransaction transaction : result.getTransactions()) {
            PaymentTransaction saved = paymentTransactionRepository.save(transaction.toEntity());
            persisted.put(transaction, saved);
        }
        return persisted;
    }

    private AchBatchDetail toAchBatchDetail(AchBatchDetailDraft draft) {
        AchBatchDetail detail = new AchBatchDetail();
        detail.setSourceFileId(draft.getSourceFileId());
        detail.setBatchNumber(draft.getBatchNumber());
        detail.setServiceClassCode(draft.getServiceClassCode());
        detail.setCompanyName(draft.getCompanyName());
        detail.setCompanyDiscretionaryData(draft.getCompanyDiscretionaryData());
        detail.setCompanyIdentification(draft.getCompanyIdentification());
        detail.setStandardEntryClassCode(draft.getStandardEntryClassCode());
        detail.setCompanyEntryDescription(draft.getCompanyEntryDescription());
        detail.setCompanyDescriptiveDate(draft.getCompanyDescriptiveDate());
        detail.setEffectiveEntryDate(draft.getEffectiveEntryDate());
        detail.setSettlementDateJulian(draft.getSettlementDateJulian());
        detail.setOriginatorStatusCode(draft.getOriginatorStatusCode());
        detail.setOriginatingDfiIdentification(draft.getOriginatingDfiIdentification());
        detail.setBatchControlTotalDebit(draft.getBatchControlTotalDebit());
        detail.setBatchControlTotalCredit(draft.getBatchControlTotalCredit());
        detail.setEntryAddendaCount(draft.getEntryAddendaCount());
        detail.setMessageAuthenticationCode(draft.getMessageAuthenticationCode());
        return detail;
    }

    private AchAddendaRecord toAchAddendaRecord(AchAddendaRecordDraft draft, Map<CanonicalTransaction, PaymentTransaction> persistedTransactions) {
        AchAddendaRecord entity = new AchAddendaRecord();
        entity.setPaymentTransaction(persistedTransactions.get(draft.getTransaction()));
        entity.setSourceFileId(draft.getSourceFileId());
        entity.setBatchNumber(draft.getBatchNumber());
        entity.setAddendaTypeCode(draft.getAddendaTypeCode());
        entity.setAddendaSequenceNumber(draft.getAddendaSequenceNumber());
        entity.setEntryDetailSequenceNumber(draft.getEntryDetailSequenceNumber());
        entity.setPaymentRelatedInformation(draft.getPaymentRelatedInformation());
        entity.setRawRecord(draft.getRawRecord());
        return entity;
    }

    private WirePaymentDetail toWirePaymentDetail(WirePaymentDetailDraft draft, Map<CanonicalTransaction, PaymentTransaction> persistedTransactions) {
        WirePaymentDetail entity = new WirePaymentDetail();
        entity.setPaymentTransaction(persistedTransactions.get(draft.getTransaction()));
        entity.setWireType(draft.getWireType());
        entity.setMessageId(draft.getMessageId());
        entity.setImad(draft.getImad());
        entity.setOmad(draft.getOmad());
        entity.setSenderBankId(draft.getSenderBankId());
        entity.setReceiverBankId(draft.getReceiverBankId());
        entity.setOriginatorName(draft.getOriginatorName());
        entity.setOriginatorAccount(draft.getOriginatorAccount());
        entity.setBeneficiaryName(draft.getBeneficiaryName());
        entity.setBeneficiaryAccount(draft.getBeneficiaryAccount());
        entity.setBusinessFunctionCode(draft.getBusinessFunctionCode());
        entity.setMessageStatus(draft.getMessageStatus());
        entity.setRawMessageJson(draft.getRawMessageJson());
        return entity;
    }

    private RtpPaymentDetail toRtpPaymentDetail(RtpPaymentDetailDraft draft, Map<CanonicalTransaction, PaymentTransaction> persistedTransactions) {
        RtpPaymentDetail entity = new RtpPaymentDetail();
        entity.setPaymentTransaction(persistedTransactions.get(draft.getTransaction()));
        entity.setMessageId(draft.getMessageId());
        entity.setEndToEndId(draft.getEndToEndId());
        entity.setRequestForPaymentId(draft.getRequestForPaymentId());
        entity.setDebtorName(draft.getDebtorName());
        entity.setDebtorAccount(draft.getDebtorAccount());
        entity.setCreditorName(draft.getCreditorName());
        entity.setCreditorAccount(draft.getCreditorAccount());
        entity.setRemittanceInformation(draft.getRemittanceInformation());
        entity.setClearingSystemReference(draft.getClearingSystemReference());
        entity.setSettlementMethod(draft.getSettlementMethod());
        entity.setMessageStatus(draft.getMessageStatus());
        entity.setRawMessageJson(draft.getRawMessageJson());
        return entity;
    }

    public ParserReplayAudit recordReplay(String sourceFileId, String requestedBy, String version, boolean dryRun, String status, String message) {
        ParserReplayAudit audit = new ParserReplayAudit();
        audit.setSourceFileId(sourceFileId);
        audit.setRequestedBy(requestedBy);
        audit.setRequestedParserVersion(version);
        audit.setDryRun(dryRun);
        audit.setStatus(status);
        audit.setMessage(message);
        return parserReplayAuditRepository.save(audit);
    }
}
