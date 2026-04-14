package com.bank.report.service;

import com.bank.report.security.UserContext;
import com.bank.shared.model.ReportFormat;
import com.bank.shared.model.ReportType;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportPresentationService {
    private static final Logger log = LoggerFactory.getLogger(ReportPresentationService.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM dd, uuuu", Locale.US);
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("MMM dd, uuuu HH:mm 'UTC'", Locale.US)
            .withZone(ZoneOffset.UTC);
    private static final DecimalFormat MONEY_FORMAT = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat INTEGER_FORMAT = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US));

    private final AccountMaskingService accountMaskingService;
    private final AchReportLayoutService achReportLayoutService;
    private final BaiReportLayoutService baiReportLayoutService;
    private final Iso20022ReportLayoutService iso20022ReportLayoutService;
    private final RtpReportLayoutService rtpReportLayoutService;
    private final WireReportLayoutService wireReportLayoutService;

    public ReportPresentationService(AccountMaskingService accountMaskingService,
                                     AchReportLayoutService achReportLayoutService,
                                     BaiReportLayoutService baiReportLayoutService,
                                     Iso20022ReportLayoutService iso20022ReportLayoutService,
                                     RtpReportLayoutService rtpReportLayoutService,
                                     WireReportLayoutService wireReportLayoutService) {
        this.accountMaskingService = accountMaskingService;
        this.achReportLayoutService = achReportLayoutService;
        this.baiReportLayoutService = baiReportLayoutService;
        this.iso20022ReportLayoutService = iso20022ReportLayoutService;
        this.rtpReportLayoutService = rtpReportLayoutService;
        this.wireReportLayoutService = wireReportLayoutService;
    }

    public byte[] render(ReportType reportType,
                         ReportFormat reportFormat,
                         List<Map<String, Object>> rows,
                         UserContext user,
                         Map<String, Object> filters,
                         String requestedBy,
                         String authorizationHeader) {
        ReportDefinition definition = definition(reportType);
        List<ReportColumn> columns = activeColumns(definition, rows);
        if (reportFormat == ReportFormat.PDF) {
            String sourceFileId = filterValue(filters, "sourceFileId");
            String templateId = filterValue(filters, "templateId");
            byte[] achPdf = switch (reportType) {
                case TRANSACTION_DETAIL -> achReportLayoutService.renderTransactionDetailPdf(sourceFileId, rows, user, authorizationHeader);
                case BATCH_SUMMARY -> achReportLayoutService.renderBatchSummaryPdf(sourceFileId, rows, authorizationHeader);
                case FILE_SUMMARY -> achReportLayoutService.renderFileSummaryPdf(sourceFileId, rows, authorizationHeader);
                default -> null;
            };
            if (achPdf != null) {
                log.info("Rendered {} {} report with ACH layout for sourceFileId={}", reportType, reportFormat, sourceFileId);
                return achPdf;
            }
            byte[] baiPdf = switch (reportType) {
                case TRANSACTION_DETAIL -> baiReportLayoutService.renderTransactionDetailPdf(sourceFileId, rows, user, authorizationHeader);
                case FILE_SUMMARY -> baiReportLayoutService.renderFileSummaryPdf(sourceFileId, rows, authorizationHeader, templateId);
                default -> null;
            };
            if (baiPdf != null) {
                log.info("Rendered {} {} report with BAI2 layout for sourceFileId={}", reportType, reportFormat, sourceFileId);
                return baiPdf;
            }
            byte[] isoPdf = switch (reportType) {
                case TRANSACTION_DETAIL -> iso20022ReportLayoutService.renderTransactionDetailPdf(sourceFileId, user, authorizationHeader);
                case FILE_SUMMARY -> iso20022ReportLayoutService.renderFileSummaryPdf(sourceFileId, user, authorizationHeader);
                case BATCH_SUMMARY -> iso20022ReportLayoutService.renderBatchSummaryPdf(sourceFileId, user, authorizationHeader);
                default -> null;
            };
            if (isoPdf != null) {
                log.info("Rendered {} {} report with ISO20022 layout for sourceFileId={}", reportType, reportFormat, sourceFileId);
                return isoPdf;
            }
            byte[] rtpPdf = switch (reportType) {
                case TRANSACTION_DETAIL -> rtpReportLayoutService.renderTransactionDetailPdf(sourceFileId, rows, user, authorizationHeader);
                case FILE_SUMMARY -> rtpReportLayoutService.renderFileSummaryPdf(sourceFileId, rows, user, authorizationHeader);
                default -> null;
            };
            if (rtpPdf != null) {
                log.info("Rendered {} {} report with RTP layout for sourceFileId={}", reportType, reportFormat, sourceFileId);
                return rtpPdf;
            }
            byte[] wirePdf = switch (reportType) {
                case TRANSACTION_DETAIL -> wireReportLayoutService.renderTransactionDetailPdf(sourceFileId, rows, user, authorizationHeader);
                case FILE_SUMMARY -> wireReportLayoutService.renderFileSummaryPdf(sourceFileId, rows, user, authorizationHeader);
                default -> null;
            };
            if (wirePdf != null) {
                log.info("Rendered {} {} report with wire layout for sourceFileId={}", reportType, reportFormat, sourceFileId);
                return wirePdf;
            }
        }
        log.info("Rendered {} {} report with generic layout for sourceFileId={}", reportType, reportFormat, filterValue(filters, "sourceFileId"));
        return switch (reportFormat) {
            case CSV -> csv(definition, columns, rows, user);
            case TXT -> txt(definition, columns, rows, user, filters, requestedBy);
            case PDF -> pdf(definition, columns, rows, user, filters, requestedBy);
        };
    }

    private String filterValue(Map<String, Object> filters, String key) {
        if (filters == null) {
            return null;
        }
        Object value = filters.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isBlank() || "null".equalsIgnoreCase(text) ? null : text;
    }

    private byte[] csv(ReportDefinition definition,
                       List<ReportColumn> columns,
                       List<Map<String, Object>> rows,
                       UserContext user) {
        StringBuilder sb = new StringBuilder();
        sb.append(columns.stream().map(ReportColumn::label).collect(Collectors.joining(","))).append('\n');
        if (rows.isEmpty()) {
            sb.append(csvValue(definition.emptyMessage())).append('\n');
            return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        for (Map<String, Object> row : rows) {
            sb.append(columns.stream()
                            .map(column -> csvValue(formatValue(column, row.get(column.key()), user)))
                            .collect(Collectors.joining(",")))
                    .append('\n');
        }
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] txt(ReportDefinition definition,
                       List<ReportColumn> columns,
                       List<Map<String, Object>> rows,
                       UserContext user,
                       Map<String, Object> filters,
                       String requestedBy) {
        StringBuilder sb = new StringBuilder();
        sb.append(definition.title()).append('\n');
        sb.append(definition.subtitle()).append('\n');
        sb.append(contextLine(filters, requestedBy)).append('\n').append('\n');

        if (rows.isEmpty()) {
            sb.append(definition.emptyMessage()).append('\n');
            return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }

        List<Integer> widths = columns.stream()
                .map(column -> widthFor(column, rows, user))
                .toList();

        sb.append(rowLine(columns.stream().map(ReportColumn::label).toList(), widths)).append('\n');
        sb.append(divider(widths)).append('\n');
        for (Map<String, Object> row : rows) {
            List<String> values = columns.stream()
                    .map(column -> formatValue(column, row.get(column.key()), user))
                    .toList();
            sb.append(rowLine(values, widths)).append('\n');
        }
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] pdf(ReportDefinition definition,
                       List<ReportColumn> columns,
                       List<Map<String, Object>> rows,
                       UserContext user,
                       Map<String, Object> filters,
                       String requestedBy) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4.rotate(), 24f, 24f, 24f, 24f);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(15, 23, 42));
            Font subtitleFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(71, 85, 105));
            Font metaFont = new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(51, 65, 85));
            Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(15, 23, 42));
            Font emptyFont = new Font(Font.HELVETICA, 11, Font.ITALIC, new Color(71, 85, 105));

            Paragraph title = new Paragraph(definition.title(), titleFont);
            title.setSpacingAfter(4f);
            document.add(title);

            Paragraph subtitle = new Paragraph(definition.subtitle(), subtitleFont);
            subtitle.setSpacingAfter(8f);
            document.add(subtitle);

            Paragraph meta = new Paragraph(contextLine(filters, requestedBy), metaFont);
            meta.setSpacingAfter(14f);
            document.add(meta);

            if (rows.isEmpty()) {
                Paragraph empty = new Paragraph(definition.emptyMessage(), emptyFont);
                empty.setSpacingBefore(10f);
                document.add(empty);
                document.close();
                return baos.toByteArray();
            }

            PdfPTable table = new PdfPTable(columns.size());
            table.setWidthPercentage(100f);
            table.setHeaderRows(1);
            table.setSpacingBefore(6f);
            float[] widths = new float[columns.size()];
            for (int index = 0; index < columns.size(); index++) {
                widths[index] = columns.get(index).width();
            }
            table.setWidths(widths);

            for (ReportColumn column : columns) {
                PdfPCell cell = new PdfPCell(new Phrase(column.label(), headerFont));
                cell.setHorizontalAlignment(horizontalAlignment(column.kind()));
                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                cell.setPadding(8f);
                cell.setBackgroundColor(new Color(30, 64, 175));
                cell.setBorderColor(new Color(191, 219, 254));
                table.addCell(cell);
            }

            for (int index = 0; index < rows.size(); index++) {
                Map<String, Object> row = rows.get(index);
                Color background = index % 2 == 0 ? Color.WHITE : new Color(248, 250, 252);
                for (ReportColumn column : columns) {
                    PdfPCell cell = new PdfPCell(new Phrase(formatValue(column, row.get(column.key()), user), bodyFont));
                    cell.setHorizontalAlignment(horizontalAlignment(column.kind()));
                    cell.setVerticalAlignment(Element.ALIGN_TOP);
                    cell.setPadding(7f);
                    cell.setBackgroundColor(background);
                    cell.setBorderColor(new Color(226, 232, 240));
                    cell.setNoWrap(false);
                    table.addCell(cell);
                }
            }

            document.add(table);
            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to render PDF report", e);
        }
    }

    private List<ReportColumn> activeColumns(ReportDefinition definition, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return definition.columns();
        }
        List<ReportColumn> active = definition.columns().stream()
                .filter(column -> column.alwaysInclude() || hasData(rows, column.key()))
                .toList();
        return active.isEmpty() ? definition.columns() : active;
    }

    private boolean hasData(List<Map<String, Object>> rows, String key) {
        return rows.stream().map(row -> row.get(key)).anyMatch(this::hasValue);
    }

    private boolean hasValue(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean) return true;
        String text = String.valueOf(value);
        return !text.isBlank();
    }

    private int widthFor(ReportColumn column, List<Map<String, Object>> rows, UserContext user) {
        int labelWidth = column.label().length();
        int valueWidth = rows.stream()
                .map(row -> formatValue(column, row.get(column.key()), user))
                .mapToInt(String::length)
                .max()
                .orElse(0);
        int base = Math.max(labelWidth, valueWidth);
        return Math.min(Math.max(base, 8), column.kind() == ValueKind.LONG_TEXT ? 40 : 26);
    }

    private String rowLine(List<String> values, List<Integer> widths) {
        StringBuilder sb = new StringBuilder();
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                sb.append(" | ");
            }
            sb.append(pad(values.get(index), widths.get(index)));
        }
        return sb.toString();
    }

    private String divider(List<Integer> widths) {
        return widths.stream()
                .map(width -> "-".repeat(width))
                .collect(Collectors.joining("-+-"));
    }

    private String pad(String value, int width) {
        String normalized = truncate(value, width);
        if (normalized.length() >= width) {
            return normalized;
        }
        return normalized + " ".repeat(width - normalized.length());
    }

    private String truncate(String value, int width) {
        if (value == null) return "";
        if (value.length() <= width) return value;
        if (width <= 3) return value.substring(0, width);
        return value.substring(0, width - 3) + "...";
    }

    private int horizontalAlignment(ValueKind kind) {
        return switch (kind) {
            case MONEY, INTEGER -> Element.ALIGN_RIGHT;
            case BOOLEAN -> Element.ALIGN_CENTER;
            default -> Element.ALIGN_LEFT;
        };
    }

    private String contextLine(Map<String, Object> filters, String requestedBy) {
        Map<String, String> parts = new LinkedHashMap<>();
        parts.put("Generated", TIMESTAMP_FORMATTER.format(Instant.now()));
        parts.put("Requested By", blankToDefault(requestedBy, "system"));
        if (filters != null && filters.get("sourceFileId") != null) {
            parts.put("Source File", String.valueOf(filters.get("sourceFileId")));
        }
        if (filters != null && filters.get("dateFrom") != null) {
            parts.put("Date From", formatDate(filters.get("dateFrom")));
        }
        if (filters != null && filters.get("dateTo") != null) {
            parts.put("Date To", formatDate(filters.get("dateTo")));
        }
        return parts.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining("   |   "));
    }

    private String formatValue(ReportColumn column, Object value, UserContext user) {
        if (value == null) {
            return "";
        }
        return switch (column.kind()) {
            case ACCOUNT -> accountMaskingService.maskAccount(String.valueOf(value), user);
            case MONEY -> formatMoney(value);
            case INTEGER -> formatInteger(value);
            case DATE -> formatDate(value);
            case TIMESTAMP -> formatTimestamp(value);
            case BOOLEAN -> formatBoolean(value);
            case STATUS -> humanizeStatus(value);
            case LONG_TEXT -> String.valueOf(value).replaceAll("\\s+", " ").trim();
            case TEXT -> String.valueOf(value);
        };
    }

    private String formatMoney(Object value) {
        BigDecimal decimal = asBigDecimal(value);
        return decimal == null ? "" : MONEY_FORMAT.format(decimal);
    }

    private String formatInteger(Object value) {
        Long number = asLong(value);
        return number == null ? "" : INTEGER_FORMAT.format(number);
    }

    private String formatDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return DATE_FORMATTER.format(localDate);
        }
        if (value instanceof Instant instant) {
            return DATE_FORMATTER.format(instant.atZone(ZoneOffset.UTC).toLocalDate());
        }
        String text = String.valueOf(value).trim();
        if (text.isBlank()) {
            return "";
        }
        try {
            return DATE_FORMATTER.format(LocalDate.parse(text));
        } catch (Exception ignored) {
        }
        try {
            return DATE_FORMATTER.format(Instant.parse(text).atZone(ZoneOffset.UTC).toLocalDate());
        } catch (Exception ignored) {
        }
        return text;
    }

    private String formatTimestamp(Object value) {
        if (value instanceof Instant instant) {
            return TIMESTAMP_FORMATTER.format(instant);
        }
        String text = String.valueOf(value).trim();
        if (text.isBlank()) {
            return "";
        }
        try {
            return TIMESTAMP_FORMATTER.format(Instant.parse(text));
        } catch (Exception ignored) {
            return text;
        }
    }

    private String formatBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool ? "Yes" : "No";
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text)) return "Yes";
        if ("false".equalsIgnoreCase(text)) return "No";
        return text;
    }

    private String humanizeStatus(Object value) {
        String text = String.valueOf(value).trim();
        if (text.isBlank()) {
            return "";
        }
        String[] parts = text.toLowerCase(Locale.US).split("[_\\s]+");
        return java.util.Arrays.stream(parts)
                .filter(part -> !part.isBlank())
                .map(part -> Character.toUpperCase(part.charAt(0)) + part.substring(1))
                .collect(Collectors.joining(" "));
    }

    private BigDecimal asBigDecimal(Object value) {
        try {
            if (value instanceof BigDecimal decimal) return decimal;
            String text = String.valueOf(value).trim();
            return text.isBlank() ? null : new BigDecimal(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Long asLong(Object value) {
        try {
            if (value instanceof Number number) return number.longValue();
            String text = String.valueOf(value).trim();
            return text.isBlank() ? null : Long.parseLong(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String csvValue(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private ReportDefinition definition(ReportType type) {
        return switch (type) {
            case TRANSACTION_DETAIL -> new ReportDefinition(
                    "Transaction Detail Report",
                    "Detailed payment activity with account, reference, amount, date, and status context.",
                    List.of(
                            new ReportColumn("sourceFileId", "Source File", 1.0f, ValueKind.TEXT, true),
                            new ReportColumn("railType", "Rail", 0.9f, ValueKind.STATUS, true),
                            new ReportColumn("batchId", "Batch", 0.9f, ValueKind.TEXT, false),
                            new ReportColumn("accountNumber", "Account", 1.1f, ValueKind.ACCOUNT, true),
                            new ReportColumn("referenceNumber", "Reference", 1.0f, ValueKind.TEXT, false),
                            new ReportColumn("traceNumber", "Trace", 1.0f, ValueKind.TEXT, false),
                            new ReportColumn("transactionCode", "Code", 0.8f, ValueKind.TEXT, false),
                            new ReportColumn("transactionDescription", "Description", 1.8f, ValueKind.LONG_TEXT, true),
                            new ReportColumn("amount", "Amount", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("currency", "Currency", 0.8f, ValueKind.TEXT, true),
                            new ReportColumn("debitCreditFlag", "Direction", 0.9f, ValueKind.STATUS, true),
                            new ReportColumn("effectiveDate", "Effective Date", 1.0f, ValueKind.DATE, false),
                            new ReportColumn("valueDate", "Value Date", 1.0f, ValueKind.DATE, false),
                            new ReportColumn("status", "Status", 0.9f, ValueKind.STATUS, true),
                            new ReportColumn("createdAt", "Created", 1.2f, ValueKind.TIMESTAMP, true)
                    ),
                    "No transactions matched the selected filters."
            );
            case FILE_SUMMARY -> new ReportDefinition(
                    "File Summary Report",
                    "Operational summary of volume, totals, exceptions, and processing timing by source file.",
                    List.of(
                            new ReportColumn("sourceFileId", "Source File", 1.0f, ValueKind.TEXT, true),
                            new ReportColumn("transactionCount", "Transactions", 0.9f, ValueKind.INTEGER, true),
                            new ReportColumn("batchCount", "Batches", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("railCount", "Rails", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("totalAmount", "Total Amount", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("debitCount", "Debits", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("creditCount", "Credits", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("exceptionCount", "Exceptions", 0.9f, ValueKind.INTEGER, true),
                            new ReportColumn("errorCount", "Errors", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("firstCreatedAt", "First Activity", 1.1f, ValueKind.TIMESTAMP, true),
                            new ReportColumn("lastCreatedAt", "Last Activity", 1.1f, ValueKind.TIMESTAMP, true)
                    ),
                    "No file summary rows are available."
            );
            case BATCH_SUMMARY -> new ReportDefinition(
                    "Batch Summary Report",
                    "Batch-level totals, currencies, statuses, and exception counts for operational review.",
                    List.of(
                            new ReportColumn("sourceFileId", "Source File", 1.0f, ValueKind.TEXT, true),
                            new ReportColumn("batchId", "Batch", 1.0f, ValueKind.TEXT, true),
                            new ReportColumn("transactionCount", "Transactions", 0.9f, ValueKind.INTEGER, true),
                            new ReportColumn("totalAmount", "Total Amount", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("debitCount", "Debits", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("creditCount", "Credits", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("exceptionCount", "Exceptions", 0.9f, ValueKind.INTEGER, true),
                            new ReportColumn("errorCount", "Errors", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("currencies", "Currencies", 0.9f, ValueKind.TEXT, true),
                            new ReportColumn("statuses", "Statuses", 1.1f, ValueKind.STATUS, true)
                    ),
                    "No batch summary rows are available."
            );
            case EXCEPTION_ERROR -> new ReportDefinition(
                    "Exception and Error Report",
                    "Transactions and parser errors requiring review, grouped in a single operational report.",
                    List.of(
                            new ReportColumn("recordType", "Record Type", 0.9f, ValueKind.STATUS, true),
                            new ReportColumn("sourceFileId", "Source File", 0.9f, ValueKind.TEXT, true),
                            new ReportColumn("batchId", "Batch", 0.8f, ValueKind.TEXT, false),
                            new ReportColumn("referenceNumber", "Reference", 0.9f, ValueKind.TEXT, false),
                            new ReportColumn("traceNumber", "Trace", 0.9f, ValueKind.TEXT, false),
                            new ReportColumn("accountNumber", "Account", 1.0f, ValueKind.ACCOUNT, false),
                            new ReportColumn("amount", "Amount", 0.9f, ValueKind.MONEY, false),
                            new ReportColumn("currency", "Currency", 0.7f, ValueKind.TEXT, false),
                            new ReportColumn("status", "Status", 0.9f, ValueKind.STATUS, true),
                            new ReportColumn("severity", "Severity", 0.8f, ValueKind.STATUS, true),
                            new ReportColumn("errorCode", "Error Code", 0.9f, ValueKind.TEXT, false),
                            new ReportColumn("lineNumber", "Line", 0.7f, ValueKind.INTEGER, false),
                            new ReportColumn("message", "Message", 2.1f, ValueKind.LONG_TEXT, true),
                            new ReportColumn("createdAt", "Created", 1.1f, ValueKind.TIMESTAMP, true)
                    ),
                    "No exception or error rows are available."
            );
            case RECONCILIATION -> new ReportDefinition(
                    "Reconciliation Report",
                    "Debit and credit balancing summary with exception and error counts by source file.",
                    List.of(
                            new ReportColumn("sourceFileId", "Source File", 1.0f, ValueKind.TEXT, true),
                            new ReportColumn("debitCount", "Debit Count", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("debitAmount", "Debit Amount", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("creditCount", "Credit Count", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("creditAmount", "Credit Amount", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("netDifference", "Net Difference", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("exceptionCount", "Exceptions", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("errorCount", "Errors", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("reconciled", "Reconciled", 0.9f, ValueKind.BOOLEAN, true)
                    ),
                    "No reconciliation rows are available."
            );
            case SETTLEMENT -> new ReportDefinition(
                    "Settlement Report",
                    "Settlement totals by date, rail, and currency with source file coverage.",
                    List.of(
                            new ReportColumn("settlementDate", "Settlement Date", 1.0f, ValueKind.DATE, true),
                            new ReportColumn("railType", "Rail", 0.9f, ValueKind.STATUS, true),
                            new ReportColumn("currency", "Currency", 0.8f, ValueKind.TEXT, true),
                            new ReportColumn("transactionCount", "Transactions", 0.9f, ValueKind.INTEGER, true),
                            new ReportColumn("debitAmount", "Debit Amount", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("creditAmount", "Credit Amount", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("netSettlementAmount", "Net Settlement", 1.0f, ValueKind.MONEY, true),
                            new ReportColumn("exceptionCount", "Exceptions", 0.8f, ValueKind.INTEGER, true),
                            new ReportColumn("sourceFileCount", "Source Files", 0.9f, ValueKind.INTEGER, true)
                    ),
                    "No settlement rows are available."
            );
        };
    }

    private record ReportDefinition(String title, String subtitle, List<ReportColumn> columns, String emptyMessage) {
    }

    private record ReportColumn(String key, String label, float width, ValueKind kind, boolean alwaysInclude) {
    }

    private enum ValueKind {
        TEXT,
        LONG_TEXT,
        ACCOUNT,
        MONEY,
        INTEGER,
        DATE,
        TIMESTAMP,
        BOOLEAN,
        STATUS
    }

    static DecimalFormat moneyFormat() {
        return MONEY_FORMAT;
    }
}
