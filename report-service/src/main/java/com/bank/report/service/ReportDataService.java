package com.bank.report.service;

import com.bank.report.integration.parser.ParserReportingClient;
import com.bank.shared.dto.ParsedTransactionDto;
import com.bank.shared.dto.SourceFileErrorDto;
import com.bank.shared.model.ReportType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class ReportDataService {
    private final ParserReportingClient parserReportingClient;

    public ReportDataService(ParserReportingClient parserReportingClient) {
        this.parserReportingClient = parserReportingClient;
    }

    public List<Map<String, Object>> buildDataset(ReportType reportType, String sourceFileId, String authorizationHeader) {
        List<ParsedTransactionDto> transactions = safeList(parserReportingClient.fetchTransactions(sourceFileId, authorizationHeader));
        List<SourceFileErrorDto> errors = safeList(parserReportingClient.fetchSourceFileErrors(sourceFileId, authorizationHeader));
        return switch (reportType) {
            case TRANSACTION_DETAIL -> transactionDetail(transactions);
            case FILE_SUMMARY -> fileSummary(transactions, errors);
            case BATCH_SUMMARY -> batchSummary(transactions, errors);
            case EXCEPTION_ERROR -> exceptionError(transactions, errors);
            case RECONCILIATION -> reconciliation(transactions, errors);
            case SETTLEMENT -> settlement(transactions);
        };
    }

    private List<Map<String, Object>> transactionDetail(List<ParsedTransactionDto> transactions) {
        return transactions.stream()
                .sorted(Comparator.comparing(ParsedTransactionDto::createdAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toTransactionRow)
                .toList();
    }

    private List<Map<String, Object>> fileSummary(List<ParsedTransactionDto> transactions, List<SourceFileErrorDto> errors) {
        Map<String, List<ParsedTransactionDto>> byFile = transactions.stream()
                .collect(Collectors.groupingBy(ParsedTransactionDto::sourceFileId));
        Map<String, Long> errorCountByFile = errors.stream()
                .collect(Collectors.groupingBy(SourceFileErrorDto::sourceFileId, Collectors.counting()));

        return Stream.concat(byFile.keySet().stream(), errorCountByFile.keySet().stream())
                .filter(key -> !isBlank(key))
                .distinct()
                .sorted()
                .map(sourceFileId -> {
                    List<ParsedTransactionDto> rows = byFile.getOrDefault(sourceFileId, List.of());
                    return orderedMap(
                            "sourceFileId", sourceFileId,
                            "transactionCount", rows.size(),
                            "batchCount", distinctCount(rows.stream().map(ParsedTransactionDto::batchId)),
                            "railCount", distinctCount(rows.stream().map(ParsedTransactionDto::railType)),
                            "totalAmount", totalAmount(rows),
                            "debitCount", countByDirection(rows, "DEBIT"),
                            "creditCount", countByDirection(rows, "CREDIT"),
                            "exceptionCount", rows.stream().filter(this::isException).count(),
                            "errorCount", errorCountByFile.getOrDefault(sourceFileId, 0L),
                            "firstCreatedAt", rows.stream().map(ParsedTransactionDto::createdAt).filter(Objects::nonNull).min(Comparator.naturalOrder()).orElse(null),
                            "lastCreatedAt", rows.stream().map(ParsedTransactionDto::createdAt).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null)
                    );
                })
                .toList();
    }

    private List<Map<String, Object>> batchSummary(List<ParsedTransactionDto> transactions, List<SourceFileErrorDto> errors) {
        Map<String, List<ParsedTransactionDto>> byBatch = transactions.stream()
                .collect(Collectors.groupingBy(row -> batchKey(row.sourceFileId(), row.batchId())));
        Map<String, Long> errorCountByFile = errors.stream()
                .collect(Collectors.groupingBy(SourceFileErrorDto::sourceFileId, Collectors.counting()));

        return byBatch.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    List<ParsedTransactionDto> rows = entry.getValue();
                    ParsedTransactionDto sample = rows.getFirst();
                    String sourceFileId = asString(sample.sourceFileId());
                    return orderedMap(
                            "sourceFileId", sourceFileId,
                            "batchId", defaultValue(sample.batchId(), "UNBATCHED"),
                            "transactionCount", rows.size(),
                            "totalAmount", totalAmount(rows),
                            "debitCount", countByDirection(rows, "DEBIT"),
                            "creditCount", countByDirection(rows, "CREDIT"),
                            "exceptionCount", rows.stream().filter(this::isException).count(),
                            "errorCount", errorCountByFile.getOrDefault(sourceFileId, 0L),
                            "currencies", joinDistinct(rows.stream().map(ParsedTransactionDto::currency)),
                            "statuses", joinDistinct(rows.stream().map(ParsedTransactionDto::status))
                    );
                })
                .toList();
    }

    private List<Map<String, Object>> exceptionError(List<ParsedTransactionDto> transactions, List<SourceFileErrorDto> errors) {
        List<Map<String, Object>> rows = new ArrayList<>();

        transactions.stream()
                .filter(this::isException)
                .sorted(Comparator.comparing(ParsedTransactionDto::createdAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(tx -> orderedMap(
                        "recordType", "EXCEPTION",
                        "sourceFileId", tx.sourceFileId(),
                        "batchId", tx.batchId(),
                        "transactionId", tx.id(),
                        "referenceNumber", tx.referenceNumber(),
                        "traceNumber", tx.traceNumber(),
                        "accountNumber", tx.accountNumber(),
                        "amount", tx.amount(),
                        "currency", tx.currency(),
                        "status", tx.status(),
                        "message", defaultValue(tx.transactionDescription(), "Transaction marked as exception"),
                        "severity", "HIGH",
                        "createdAt", tx.createdAt()
                ))
                .forEach(rows::add);

        errors.stream()
                .sorted(Comparator.comparing(SourceFileErrorDto::createdAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(error -> orderedMap(
                        "recordType", "ERROR",
                        "sourceFileId", error.sourceFileId(),
                        "batchId", null,
                        "transactionId", null,
                        "referenceNumber", null,
                        "traceNumber", null,
                        "accountNumber", null,
                        "amount", null,
                        "currency", null,
                        "status", error.sectionType(),
                        "message", error.errorMessage(),
                        "severity", error.severity(),
                        "errorCode", error.errorCode(),
                        "lineNumber", error.lineNumber(),
                        "createdAt", error.createdAt()
                ))
                .forEach(rows::add);

        return rows;
    }

    private List<Map<String, Object>> reconciliation(List<ParsedTransactionDto> transactions, List<SourceFileErrorDto> errors) {
        Map<String, List<ParsedTransactionDto>> byFile = transactions.stream()
                .collect(Collectors.groupingBy(ParsedTransactionDto::sourceFileId));
        Map<String, Long> errorCountByFile = errors.stream()
                .collect(Collectors.groupingBy(SourceFileErrorDto::sourceFileId, Collectors.counting()));

        return Stream.concat(byFile.keySet().stream(), errorCountByFile.keySet().stream())
                .filter(key -> !isBlank(key))
                .distinct()
                .sorted()
                .map(sourceFileId -> {
                    List<ParsedTransactionDto> rows = byFile.getOrDefault(sourceFileId, List.of());
                    BigDecimal debitAmount = totalForDirection(rows, "DEBIT");
                    BigDecimal creditAmount = totalForDirection(rows, "CREDIT");
                    BigDecimal netDifference = creditAmount.subtract(debitAmount);
                    long exceptionCount = rows.stream().filter(this::isException).count();
                    long errorCount = errorCountByFile.getOrDefault(sourceFileId, 0L);
                    return orderedMap(
                            "sourceFileId", sourceFileId,
                            "debitCount", countByDirection(rows, "DEBIT"),
                            "creditCount", countByDirection(rows, "CREDIT"),
                            "debitAmount", debitAmount,
                            "creditAmount", creditAmount,
                            "netDifference", netDifference,
                            "exceptionCount", exceptionCount,
                            "errorCount", errorCount,
                            "reconciled", exceptionCount == 0 && errorCount == 0 && netDifference.compareTo(BigDecimal.ZERO) == 0
                    );
                })
                .toList();
    }

    private List<Map<String, Object>> settlement(List<ParsedTransactionDto> transactions) {
        return transactions.stream()
                .collect(Collectors.groupingBy(tx -> settlementKey(tx.railType(), tx.currency(), settlementDate(tx))))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    List<ParsedTransactionDto> rows = entry.getValue();
                    ParsedTransactionDto sample = rows.getFirst();
                    BigDecimal debitAmount = totalForDirection(rows, "DEBIT");
                    BigDecimal creditAmount = totalForDirection(rows, "CREDIT");
                    return orderedMap(
                            "settlementDate", settlementDate(sample),
                            "railType", sample.railType(),
                            "currency", sample.currency(),
                            "transactionCount", rows.size(),
                            "debitAmount", debitAmount,
                            "creditAmount", creditAmount,
                            "netSettlementAmount", creditAmount.subtract(debitAmount),
                            "exceptionCount", rows.stream().filter(this::isException).count(),
                            "sourceFileCount", distinctCount(rows.stream().map(ParsedTransactionDto::sourceFileId))
                    );
                })
                .toList();
    }

    private <T> List<T> safeList(List<T> rows) {
        return rows == null ? List.of() : rows;
    }

    private boolean isException(ParsedTransactionDto row) {
        return row.exceptionFlag();
    }

    private long countByDirection(List<ParsedTransactionDto> rows, String direction) {
        return rows.stream().filter(row -> direction.equalsIgnoreCase(asString(row.debitCreditFlag()))).count();
    }

    private BigDecimal totalForDirection(List<ParsedTransactionDto> rows, String direction) {
        return rows.stream()
                .filter(row -> direction.equalsIgnoreCase(asString(row.debitCreditFlag())))
                .map(ParsedTransactionDto::amount)
                .map(this::asBigDecimal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalAmount(List<ParsedTransactionDto> rows) {
        return rows.stream().map(ParsedTransactionDto::amount).map(this::asBigDecimal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long distinctCount(Stream<String> values) {
        return values.filter(value -> !isBlank(value)).distinct().count();
    }

    private String joinDistinct(Stream<String> values) {
        return values.filter(value -> !isBlank(value)).distinct().sorted().collect(Collectors.joining(", "));
    }

    private String batchKey(String sourceFileId, String batchId) {
        return defaultValue(sourceFileId, "") + "::" + defaultValue(batchId, "UNBATCHED");
    }

    private String settlementKey(String railType, String currency, LocalDate settlementDate) {
        return defaultValue(railType, "") + "::" + defaultValue(currency, "") + "::" + String.valueOf(settlementDate);
    }

    private LocalDate settlementDate(ParsedTransactionDto row) {
        Instant instant = firstNonNullInstant(row.valueDate(), row.effectiveDate(), row.postingDate(), row.createdAt());
        return instant == null ? null : instant.atZone(ZoneOffset.UTC).toLocalDate();
    }

    private Instant firstNonNullInstant(Object... values) {
        for (Object value : values) {
            Instant instant = asInstant(value);
            if (instant != null) return instant;
        }
        return null;
    }

    private Instant asInstant(Object value) {
        if (value == null) return null;
        if (value instanceof Instant instant) return instant;
        String text = asString(value);
        if (isBlank(text)) return null;
        try {
            return Instant.parse(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal decimal) return decimal;
        String text = asString(value);
        if (isBlank(text)) return BigDecimal.ZERO;
        return new BigDecimal(text);
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String defaultValue(String value, String fallback) {
        return isBlank(value) ? fallback : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Map<String, Object> toTransactionRow(ParsedTransactionDto tx) {
        return orderedMap(
                "id", tx.id(),
                "sourceFileId", tx.sourceFileId(),
                "tenantId", tx.tenantId(),
                "batchId", tx.batchId(),
                "railType", tx.railType(),
                "sourceFormat", tx.sourceFormat(),
                "accountNumber", tx.accountNumber(),
                "referenceNumber", tx.referenceNumber(),
                "traceNumber", tx.traceNumber(),
                "transactionCode", tx.transactionCode(),
                "transactionDescription", tx.transactionDescription(),
                "amount", tx.amount(),
                "currency", tx.currency(),
                "debitCreditFlag", tx.debitCreditFlag(),
                "effectiveDate", tx.effectiveDate(),
                "postingDate", tx.postingDate(),
                "valueDate", tx.valueDate(),
                "senderName", tx.senderName(),
                "receiverName", tx.receiverName(),
                "status", tx.status(),
                "exceptionFlag", tx.exceptionFlag(),
                "rawPayloadJson", tx.rawPayloadJson(),
                "parserVersion", tx.parserVersion(),
                "createdAt", tx.createdAt()
        );
    }

    private Map<String, Object> orderedMap(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }
}
