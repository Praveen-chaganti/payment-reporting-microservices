package com.bank.parser.engine.ach;

import com.bank.parser.model.CanonicalTransaction;
import com.bank.parser.engine.spi.AbstractParserSupport;
import com.bank.parser.engine.spi.AchAddendaRecordDraft;
import com.bank.parser.engine.spi.AchBatchDetailDraft;
import com.bank.parser.engine.spi.ParseError;
import com.bank.parser.engine.spi.ParseResult;
import com.bank.parser.engine.spi.PaymentFileParser;
import com.bank.shared.dto.FileReceivedEvent;
import com.bank.shared.model.FileType;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Component
public class NachaParser extends AbstractParserSupport implements PaymentFileParser {
    private static final int RECORD_LENGTH = 94;

    @Override
    public boolean supports(FileReceivedEvent event) {
        return event.declaredType() == FileType.NACHA;
    }

    @Override
    public ParseResult parse(FileReceivedEvent event, InputStream inputStream) throws Exception {
        ParseResult result = new ParseResult();
        result.setParserVersion(parserVersion());
        result.setSourceFormat("ACH/NACHA");
        BatchContext batchContext = new BatchContext();
        int batchCount = 0;
        int fileEntryAndAddendaCount = 0;
        int lineNo = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;

                char recordType = line.charAt(0);
                switch (recordType) {
                    case '1' -> validateRecordLength(lineNo, "FILE_HEADER", line);
                    case '5' -> {
                        validateRecordLength(lineNo, "BATCH_HEADER", line);
                        batchContext = parseBatchHeader(line);
                        batchCount++;
                    }
                    case '6' -> {
                        validateRecordLength(lineNo, "ENTRY_DETAIL", line);
                        CanonicalTransaction tx = parseEntry(event, line, batchContext);
                        result.addTransaction(tx);
                        batchContext.lastTransaction = tx;
                        batchContext.entryAndAddendaCount++;
                        fileEntryAndAddendaCount++;
                    }
                    case '7' -> {
                        validateRecordLength(lineNo, "ADDENDA", line);
                        if (batchContext.lastTransaction == null) {
                            result.addError(new ParseError(lineNo, "ADDENDA", "ACH_ADDENDA_ORPHAN", "Encountered addenda record without a preceding entry detail record", "ERROR", line));
                        } else {
                            applyAddenda(result, batchContext, line);
                            batchContext.entryAndAddendaCount++;
                            fileEntryAndAddendaCount++;
                        }
                    }
                    case '8' -> {
                        validateRecordLength(lineNo, "BATCH_CONTROL", line);
                        String expectedRaw = safeSlice(line, 4, 10).trim();
                        if (!expectedRaw.isBlank()) {
                            try {
                                int expected = Integer.parseInt(expectedRaw);
                                if (expected != batchContext.entryAndAddendaCount) {
                                    result.addError(new ParseError(lineNo, "BATCH_CONTROL", "ACH_BATCH_COUNT_MISMATCH", "Expected entries/addenda=" + expected + " actual=" + batchContext.entryAndAddendaCount, "ERROR", line));
                                }
                            } catch (NumberFormatException ignored) {
                                result.addError(new ParseError(lineNo, "BATCH_CONTROL", "ACH_BATCH_COUNT_INVALID", "Batch control count is not numeric", "ERROR", line));
                            }
                        }
                        String expectedBatchId = safeSlice(line, 87, 94).trim();
                        if (!expectedBatchId.isBlank() && batchContext.batchId != null && !expectedBatchId.equals(batchContext.batchId)) {
                            result.addError(new ParseError(lineNo, "BATCH_CONTROL", "ACH_BATCH_ID_MISMATCH", "Batch control batch number does not match the active batch header", "ERROR", line));
                        }
                        result.addAchBatchDetail(toAchBatchDetailDraft(event, batchContext, line));
                        batchContext.lastTransaction = null;
                    }
                    case '9' -> validateFileControl(result, lineNo, line, batchCount, fileEntryAndAddendaCount);
                    default -> result.addError(new ParseError(lineNo, "UNKNOWN", "ACH_UNKNOWN_RECORD", "Unsupported ACH record type: " + recordType, "WARN", line));
                }
            }
        }

        return result;
    }

    @Override
    public String parserVersion() { return "nacha-v2.1.0"; }

    private void validateRecordLength(int lineNo, String sectionType, String line) {
        if (line.length() < RECORD_LENGTH) {
            throw new IllegalArgumentException(sectionType + " record at line " + lineNo + " has invalid length " + line.length() + "; expected 94");
        }
    }

    private BatchContext parseBatchHeader(String line) {
        BatchContext context = new BatchContext();
        context.serviceClassCode = safeSlice(line, 1, 4).trim();
        context.batchId = safeSlice(line, 87, 94).trim();
        context.companyName = safeSlice(line, 4, 20).trim();
        context.companyDiscretionaryData = safeSlice(line, 20, 40).trim();
        context.companyId = safeSlice(line, 40, 50).trim();
        context.standardEntryClassCode = safeSlice(line, 50, 53).trim();
        context.companyEntryDescription = safeSlice(line, 53, 63).trim();
        context.companyDescriptiveDate = safeSlice(line, 63, 69).trim();
        context.effectiveDate = parseDate(safeSlice(line, 69, 75));
        context.settlementDateJulian = safeSlice(line, 75, 78).trim();
        context.originatorStatusCode = safeSlice(line, 78, 79).trim();
        context.originatingDfiIdentification = safeSlice(line, 79, 87).trim();
        return context;
    }

    private CanonicalTransaction parseEntry(FileReceivedEvent event, String line, BatchContext batchContext) {
        CanonicalTransaction tx = baseTx(event);
        String transactionCode = safeSlice(line, 1, 3).trim();
        String receivingDfi = safeSlice(line, 3, 11).trim();
        String checkDigit = safeSlice(line, 11, 12).trim();
        String accountNumber = safeSlice(line, 12, 29).trim();
        String individualId = safeSlice(line, 39, 54).trim();
        String individualName = safeSlice(line, 54, 76).trim();
        String addendaIndicator = safeSlice(line, 78, 79).trim();
        String traceNumber = safeSlice(line, 79, 94).trim();

        tx.setBatchId(batchContext.batchId);
        tx.setRailType("ACH");
        tx.setSourceFormat("ACH/NACHA");
        tx.setSenderName(batchContext.companyName);
        tx.setReceiverName(individualName);
        tx.setAccountNumber(accountNumber);
        tx.setAmount(cents(safeSlice(line, 29, 39)));
        tx.setTransactionCode(transactionCode);
        tx.setTransactionDescription(buildTransactionDescription(batchContext));
        tx.setDebitCreditFlag(debitCreditFlag(transactionCode));
        tx.setTraceNumber(traceNumber);
        tx.setReferenceNumber(!individualId.isBlank() ? individualId : traceNumber);
        tx.setEffectiveDate(batchContext.effectiveDate);
        tx.setValueDate(batchContext.effectiveDate);
        tx.setPostingDate(batchContext.effectiveDate == null ? tx.getPostingDate() : batchContext.effectiveDate);
        tx.setRawPayloadJson(rawRecordJson(line));

        if (!receivingDfi.isBlank() || !checkDigit.isBlank()) {
            tx.setSenderName(buildSenderName(batchContext, receivingDfi + checkDigit));
        }
        if ("1".equals(addendaIndicator)) {
            tx.setReferenceNumber(tx.getReferenceNumber() + "|ADDENDA_EXPECTED");
        }
        return tx;
    }

    private void applyAddenda(ParseResult result, BatchContext batchContext, String line) {
        CanonicalTransaction tx = batchContext.lastTransaction;
        String paymentRelatedInformation = safeSlice(line, 3, 83).trim();
        if (!paymentRelatedInformation.isBlank()) {
            tx.setTransactionDescription(tx.getTransactionDescription() + " | " + paymentRelatedInformation);
        }
        tx.setReferenceNumber((tx.getReferenceNumber() == null ? "" : tx.getReferenceNumber()) + "|ADDENDA");
        AchAddendaRecordDraft draft = new AchAddendaRecordDraft();
        draft.setTransaction(tx);
        draft.setSourceFileId(tx.getSourceFileId());
        draft.setBatchNumber(batchContext.batchId);
        draft.setAddendaTypeCode(safeSlice(line, 1, 3).trim());
        draft.setPaymentRelatedInformation(paymentRelatedInformation);
        draft.setAddendaSequenceNumber(parseInteger(safeSlice(line, 83, 87).trim()));
        draft.setEntryDetailSequenceNumber(safeSlice(line, 87, 94).trim());
        draft.setRawRecord(line);
        result.addAchAddendaRecord(draft);
    }

    private AchBatchDetailDraft toAchBatchDetailDraft(FileReceivedEvent event, BatchContext batchContext, String line) {
        AchBatchDetailDraft draft = new AchBatchDetailDraft();
        draft.setSourceFileId(String.valueOf(event.fileId()));
        draft.setBatchNumber(batchContext.batchId);
        draft.setServiceClassCode(batchContext.serviceClassCode);
        draft.setCompanyName(batchContext.companyName);
        draft.setCompanyDiscretionaryData(batchContext.companyDiscretionaryData);
        draft.setCompanyIdentification(batchContext.companyId);
        draft.setStandardEntryClassCode(batchContext.standardEntryClassCode);
        draft.setCompanyEntryDescription(batchContext.companyEntryDescription);
        draft.setCompanyDescriptiveDate(batchContext.companyDescriptiveDate);
        draft.setEffectiveEntryDate(batchContext.effectiveDate == null ? null : batchContext.effectiveDate.atZone(ZoneOffset.UTC).toLocalDate());
        draft.setSettlementDateJulian(batchContext.settlementDateJulian);
        draft.setOriginatorStatusCode(batchContext.originatorStatusCode);
        draft.setOriginatingDfiIdentification(batchContext.originatingDfiIdentification);
        draft.setEntryAddendaCount(parseInteger(safeSlice(line, 4, 10).trim()));
        draft.setBatchControlTotalDebit(cents(safeSlice(line, 20, 32)));
        draft.setBatchControlTotalCredit(cents(safeSlice(line, 32, 44)));
        draft.setMessageAuthenticationCode(safeSlice(line, 54, 73).trim());
        return draft;
    }

    private void validateFileControl(ParseResult result, int lineNo, String line, int actualBatchCount, int actualEntryAndAddendaCount) {
        if (line.length() < RECORD_LENGTH) {
            throw new IllegalArgumentException("FILE_CONTROL record at line " + lineNo + " has invalid length " + line.length() + "; expected 94");
        }
        validateNumericTotal(result, lineNo, line, "FILE_CONTROL", "ACH_FILE_BATCH_COUNT_INVALID", safeSlice(line, 1, 7), actualBatchCount, "batch count");
        validateNumericTotal(result, lineNo, line, "FILE_CONTROL", "ACH_FILE_ENTRY_COUNT_INVALID", safeSlice(line, 13, 21), actualEntryAndAddendaCount, "entries/addenda count");
    }

    private void validateNumericTotal(ParseResult result, int lineNo, String line, String sectionType, String invalidCode, String rawValue, int actualValue, String label) {
        String trimmed = rawValue.trim();
        if (trimmed.isBlank()) {
            return;
        }
        try {
            int expected = Integer.parseInt(trimmed);
            if (expected != actualValue) {
                result.addError(new ParseError(lineNo, sectionType, invalidCode.replace("_INVALID", "_MISMATCH"), "Expected " + label + "=" + expected + " actual=" + actualValue, "ERROR", line));
            }
        } catch (NumberFormatException ignored) {
            result.addError(new ParseError(lineNo, sectionType, invalidCode, "File control " + label + " is not numeric", "ERROR", line));
        }
    }

    private String buildTransactionDescription(BatchContext batchContext) {
        String secCode = batchContext.standardEntryClassCode == null ? "" : batchContext.standardEntryClassCode;
        String description = batchContext.companyEntryDescription == null ? "" : batchContext.companyEntryDescription;
        String joined = (secCode + " " + description).trim();
        return joined.isBlank() ? "NACHA Entry" : joined;
    }

    private String buildSenderName(BatchContext batchContext, String receivingDfi) {
        String company = batchContext.companyName == null ? "" : batchContext.companyName;
        String companyId = batchContext.companyId == null ? "" : batchContext.companyId;
        String dfi = receivingDfi == null ? "" : receivingDfi;
        return (company + " " + companyId + " " + dfi).trim();
    }

    private String debitCreditFlag(String transactionCode) {
        if (transactionCode == null || transactionCode.isBlank()) {
            return "UNKNOWN";
        }
        char firstDigit = transactionCode.charAt(0);
        return (firstDigit == '2' || firstDigit == '3') ? "CREDIT" : "DEBIT";
    }

    private Instant parseDate(String rawDate) {
        String trimmed = rawDate == null ? "" : rawDate.trim();
        if (trimmed.length() != 6 || !trimmed.chars().allMatch(Character::isDigit)) {
            return null;
        }
        int year = 2000 + Integer.parseInt(trimmed.substring(0, 2));
        int month = Integer.parseInt(trimmed.substring(2, 4));
        int day = Integer.parseInt(trimmed.substring(4, 6));
        return LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private Integer parseInteger(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(rawValue);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static class BatchContext {
        private String serviceClassCode;
        private String batchId;
        private String companyName;
        private String companyDiscretionaryData;
        private String companyId;
        private String standardEntryClassCode;
        private String companyEntryDescription;
        private String companyDescriptiveDate;
        private Instant effectiveDate;
        private String settlementDateJulian;
        private String originatorStatusCode;
        private String originatingDfiIdentification;
        private CanonicalTransaction lastTransaction;
        private int entryAndAddendaCount;
    }
}
