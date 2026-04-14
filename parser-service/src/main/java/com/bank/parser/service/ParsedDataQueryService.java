package com.bank.parser.service;

import com.bank.parser.model.PaymentTransaction;
import com.bank.parser.model.SourceFileError;
import com.bank.parser.repository.PaymentTransactionRepository;
import com.bank.parser.repository.SourceFileErrorRepository;
import com.bank.shared.dto.ParsedTransactionDto;
import com.bank.shared.dto.SourceFileErrorDto;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ParsedDataQueryService {
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final SourceFileErrorRepository sourceFileErrorRepository;

    public ParsedDataQueryService(PaymentTransactionRepository paymentTransactionRepository,
                                  SourceFileErrorRepository sourceFileErrorRepository) {
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.sourceFileErrorRepository = sourceFileErrorRepository;
    }

    public List<ParsedTransactionDto> listTransactions(String sourceFileId) {
        List<PaymentTransaction> transactions = sourceFileId == null
                ? paymentTransactionRepository.findAll()
                : paymentTransactionRepository.findBySourceFileId(sourceFileId);
        return transactions.stream().map(this::toResponse).toList();
    }

    public List<SourceFileErrorDto> listSourceFileErrors(String sourceFileId) {
        List<SourceFileError> errors = sourceFileId == null
                ? sourceFileErrorRepository.findAll()
                : sourceFileErrorRepository.findBySourceFileId(sourceFileId);
        return errors.stream().map(this::toResponse).toList();
    }

    private ParsedTransactionDto toResponse(PaymentTransaction transaction) {
        return new ParsedTransactionDto(
                transaction.getId(),
                transaction.getSourceFileId(),
                transaction.getTenantId(),
                transaction.getBatchId(),
                transaction.getRailType(),
                transaction.getSourceFormat(),
                transaction.getAccountNumber(),
                transaction.getReferenceNumber(),
                transaction.getTraceNumber(),
                transaction.getTransactionCode(),
                transaction.getTransactionDescription(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getDebitCreditFlag(),
                transaction.getEffectiveDate(),
                transaction.getPostingDate(),
                transaction.getValueDate(),
                transaction.getSenderName(),
                transaction.getReceiverName(),
                transaction.getStatus(),
                transaction.isExceptionFlag(),
                transaction.getRawPayloadJson(),
                transaction.getParserVersion(),
                transaction.getCreatedAt()
        );
    }

    private SourceFileErrorDto toResponse(SourceFileError error) {
        return new SourceFileErrorDto(
                error.getId(),
                error.getSourceFileId(),
                error.getLineNumber(),
                error.getSectionType(),
                error.getErrorCode(),
                error.getErrorMessage(),
                error.getSeverity(),
                error.getRawLine(),
                error.getCreatedAt()
        );
    }
}
