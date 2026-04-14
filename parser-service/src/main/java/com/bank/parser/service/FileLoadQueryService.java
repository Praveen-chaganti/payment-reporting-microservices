package com.bank.parser.service;

import com.bank.parser.dto.FileLoadEventResponse;
import com.bank.parser.dto.FileLoadSummaryResponse;
import com.bank.parser.model.ParserReplayAudit;
import com.bank.parser.model.PaymentTransaction;
import com.bank.parser.model.SourceFileError;
import com.bank.parser.repository.AchAddendaRecordRepository;
import com.bank.parser.repository.AchBatchDetailRepository;
import com.bank.parser.repository.ParserReplayAuditRepository;
import com.bank.parser.repository.PaymentTransactionRepository;
import com.bank.parser.repository.RtpPaymentDetailRepository;
import com.bank.parser.repository.SourceFileErrorRepository;
import com.bank.parser.repository.WirePaymentDetailRepository;
import com.bank.shared.dto.SourceFileErrorDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class FileLoadQueryService {
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final SourceFileErrorRepository sourceFileErrorRepository;
    private final ParserReplayAuditRepository parserReplayAuditRepository;
    private final AchBatchDetailRepository achBatchDetailRepository;
    private final AchAddendaRecordRepository achAddendaRecordRepository;
    private final WirePaymentDetailRepository wirePaymentDetailRepository;
    private final RtpPaymentDetailRepository rtpPaymentDetailRepository;

    public FileLoadQueryService(PaymentTransactionRepository paymentTransactionRepository,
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

    public FileLoadSummaryResponse getSummary(String sourceFileId) {
        List<PaymentTransaction> transactions = paymentTransactionRepository.findBySourceFileId(sourceFileId);
        List<SourceFileError> errors = sourceFileErrorRepository.findBySourceFileId(sourceFileId);
        List<ParserReplayAudit> audits = parserReplayAuditRepository.findBySourceFileIdOrderByCreatedAtDesc(sourceFileId);

        ParserReplayAudit latestAudit = audits.isEmpty() ? null : audits.get(0);
        PaymentTransaction latestTransaction = transactions.stream()
                .max(Comparator.comparing(PaymentTransaction::getCreatedAt))
                .orElse(null);
        SourceFileError latestError = errors.stream()
                .max(Comparator.comparing(SourceFileError::getCreatedAt))
                .orElse(null);

        String latestStatus;
        if (latestAudit != null && latestAudit.getStatus() != null && !latestAudit.getStatus().isBlank()) {
            latestStatus = latestAudit.getStatus();
        } else if (!transactions.isEmpty()) {
            latestStatus = "SUCCESS";
        } else if (!errors.isEmpty()) {
            latestStatus = "FAILED";
        } else {
            latestStatus = "PENDING";
        }

        String latestParserVersion = latestTransaction != null && latestTransaction.getParserVersion() != null
                ? latestTransaction.getParserVersion()
                : latestAudit == null ? null : latestAudit.getRequestedParserVersion();

        Instant lastProcessedAt = maxInstant(
                latestAudit == null ? null : latestAudit.getCreatedAt(),
                latestTransaction == null ? null : latestTransaction.getCreatedAt(),
                latestError == null ? null : latestError.getCreatedAt()
        );

        return new FileLoadSummaryResponse(
                sourceFileId,
                latestStatus,
                transactions.size(),
                errors.size(),
                latestParserVersion,
                lastProcessedAt
        );
    }

    public List<FileLoadEventResponse> listEvents(String sourceFileId) {
        List<FileLoadEventResponse> events = new ArrayList<>();

        parserReplayAuditRepository.findBySourceFileIdOrderByCreatedAtDesc(sourceFileId)
                .forEach(audit -> events.add(new FileLoadEventResponse(
                        audit.getId(),
                        audit.getStatus(),
                        audit.getMessage(),
                        audit.getRequestedParserVersion(),
                        audit.getCreatedAt()
                )));

        if (events.isEmpty()) {
            FileLoadSummaryResponse summary = getSummary(sourceFileId);
            if (summary.transactionCount() > 0 || summary.errorCount() > 0) {
                events.add(new FileLoadEventResponse(
                        null,
                        summary.latestStatus(),
                        "Parser data is present for this file.",
                        summary.latestParserVersion(),
                        summary.lastProcessedAt()
                ));
            }
        }

        events.sort(Comparator.comparing(FileLoadEventResponse::createdAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
        return events;
    }

    public List<SourceFileErrorDto> listErrors(String sourceFileId) {
        return sourceFileErrorRepository.findBySourceFileId(sourceFileId).stream()
                .map(error -> new SourceFileErrorDto(
                        error.getId(),
                        error.getSourceFileId(),
                        error.getLineNumber(),
                        error.getSectionType(),
                        error.getErrorCode(),
                        error.getErrorMessage(),
                        error.getSeverity(),
                        error.getRawLine(),
                        error.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public Map<String, Object> purgeFileData(String sourceFileId) {
        achAddendaRecordRepository.deleteBySourceFileId(sourceFileId);
        achBatchDetailRepository.deleteBySourceFileId(sourceFileId);
        wirePaymentDetailRepository.deleteByPaymentTransaction_SourceFileId(sourceFileId);
        rtpPaymentDetailRepository.deleteByPaymentTransaction_SourceFileId(sourceFileId);
        sourceFileErrorRepository.deleteBySourceFileId(sourceFileId);
        paymentTransactionRepository.deleteBySourceFileId(sourceFileId);
        parserReplayAuditRepository.deleteBySourceFileId(sourceFileId);
        return Map.of("sourceFileId", sourceFileId, "status", "PURGED");
    }

    private Instant maxInstant(Instant... values) {
        Instant latest = null;
        for (Instant value : values) {
            if (value != null && (latest == null || value.isAfter(latest))) {
                latest = value;
            }
        }
        return latest;
    }
}
