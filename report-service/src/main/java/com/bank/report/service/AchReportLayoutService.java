package com.bank.report.service;

import com.bank.report.integration.intake.IntakeReportingClient;
import com.bank.report.security.UserContext;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AchReportLayoutService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("America/New_York");
    private static final DateTimeFormatter PAGE_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.US);
    private static final DateTimeFormatter FILE_DATE_TIME = DateTimeFormatter.ofPattern("MM/dd/uuuu HH:mm", Locale.US);
    private static final DateTimeFormatter REPORT_STAMP = DateTimeFormatter.ofPattern("MM/dd/uuuu HH:mm:ss z", Locale.US);
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("MM/dd/uuuu", Locale.US);

    private final IntakeReportingClient intakeReportingClient;
    private final AccountMaskingService accountMaskingService;

    public AchReportLayoutService(IntakeReportingClient intakeReportingClient,
                                  AccountMaskingService accountMaskingService) {
        this.intakeReportingClient = intakeReportingClient;
        this.accountMaskingService = accountMaskingService;
    }

    public byte[] renderTransactionDetailPdf(String sourceFileId,
                                             List<Map<String, Object>> rows,
                                             UserContext user,
                                             String authorizationHeader) {
        AchReportDocument ach = load(sourceFileId, rows, authorizationHeader);
        if (ach == null || ach.batches().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new AchPageEvent(pageDate(ach)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 34, Font.BOLD);
            Font companyFont = new Font(Font.HELVETICA, 22, Font.BOLD);
            Font lineFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font centerFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 15, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 15, Font.BOLD);

            addCentered(document, "ACH Detail Report", titleFont, 20f);
            addLeft(document, safe(ach.fileHeader().originName()), companyFont, 18f);
            addLeft(document, "From: " + safe(ach.fileHeader().originRouting()) + " - " + safe(ach.fileHeader().originName()), lineFont, 10f);
            addLeft(document, "To: " + safe(ach.fileHeader().destinationRouting()) + " - " + safe(ach.fileHeader().destinationName()), lineFont, 8f);
            addLeft(document, "File Date and Time: " + formatFileDateTime(ach.fileHeader().createdAt()), lineFont, 26f);
            addCentered(document, "ACH Payment and Remittance Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), centerFont, 46f);

            for (int batchIndex = 0; batchIndex < ach.batches().size(); batchIndex++) {
                AchBatch batch = ach.batches().get(batchIndex);
                addSection(document, "ORIGINATOR", sectionFont, batchIndex == 0 ? 18f : 28f);
                document.add(originatorTable(batch, bodyFont));
                addSection(document, "RECEIVER AND ADDENDA RECORD(S)", sectionFont, 28f);
                document.add(receiverTable(batch.entries(), user, bodyFont, bodyBold));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    public byte[] renderBatchSummaryPdf(String sourceFileId,
                                        List<Map<String, Object>> rows,
                                        String authorizationHeader) {
        AchReportDocument ach = load(sourceFileId, rows, authorizationHeader);
        if (ach == null || ach.batches().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new AchPageEvent(pageDate(ach)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font companyFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font lineFont = new Font(Font.HELVETICA, 14, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 13, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 13, Font.BOLD);

            addSummaryHeader(document, ach, "ACH Batch Summary Report", titleFont, companyFont, lineFont);
            addSection(document, "BATCH PORTFOLIO", sectionFont, 24f);
            document.add(summaryOverviewTable(List.of(
                    List.of(
                            "Batch Count: " + ach.batches().size(),
                            "Transaction Count: " + totalTransactionCount(ach),
                            "Addenda Count: " + totalAddendaCount(ach)
                    ),
                    List.of(
                            "Debit Total: $" + formatMoney(totalDebit(ach)),
                            "Credit Total: $" + formatMoney(totalCredit(ach)),
                            "Net Amount: $" + formatMoney(totalCredit(ach).subtract(totalDebit(ach)))
                    )
            ), bodyFont));

            for (int batchIndex = 0; batchIndex < ach.batches().size(); batchIndex++) {
                AchBatch batch = ach.batches().get(batchIndex);
                addSection(document, "BATCH " + safe(batch.header().batchNumber()), bodyBold, batchIndex == 0 ? 20f : 28f);
                document.add(batchSummaryTable(batch, bodyFont));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    public byte[] renderFileSummaryPdf(String sourceFileId,
                                       List<Map<String, Object>> rows,
                                       String authorizationHeader) {
        AchReportDocument ach = load(sourceFileId, rows, authorizationHeader);
        if (ach == null || ach.batches().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new AchPageEvent(pageDate(ach)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font companyFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font lineFont = new Font(Font.HELVETICA, 14, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 13, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 13, Font.BOLD);

            addSummaryHeader(document, ach, "ACH File Summary Report", titleFont, companyFont, lineFont);
            addSection(document, "FILE OVERVIEW", sectionFont, 24f);
            document.add(summaryOverviewTable(List.of(
                    List.of(
                            "Origin: " + safe(ach.fileHeader().originRouting()) + " - " + safe(ach.fileHeader().originName()),
                            "Destination: " + safe(ach.fileHeader().destinationRouting()) + " - " + safe(ach.fileHeader().destinationName()),
                            "File Date and Time: " + formatFileDateTime(ach.fileHeader().createdAt())
                    ),
                    List.of(
                            "Batch Count: " + ach.batches().size(),
                            "Transaction Count: " + totalTransactionCount(ach),
                            "Addenda Count: " + totalAddendaCount(ach)
                    ),
                    List.of(
                            "Debit Total: $" + formatMoney(totalDebit(ach)),
                            "Credit Total: $" + formatMoney(totalCredit(ach)),
                            "Net Amount: $" + formatMoney(totalCredit(ach).subtract(totalDebit(ach)))
                    )
            ), bodyFont));

            addSection(document, "BATCH SNAPSHOT", sectionFont, 28f);
            for (int batchIndex = 0; batchIndex < ach.batches().size(); batchIndex++) {
                AchBatch batch = ach.batches().get(batchIndex);
                addSection(document, safe(batch.header().companyName()) + " / BATCH " + safe(batch.header().batchNumber()), bodyBold, batchIndex == 0 ? 10f : 20f);
                document.add(batchSummaryTable(batch, bodyFont));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    private AchReportDocument load(String sourceFileId,
                                   List<Map<String, Object>> rows,
                                   String authorizationHeader) {
        if (sourceFileId == null || sourceFileId.isBlank()) {
            return null;
        }

        byte[] rawContent;
        try {
            rawContent = intakeReportingClient.fetchSourceFileContent(sourceFileId, authorizationHeader);
        } catch (Exception ignored) {
            return null;
        }
        if (rawContent == null || rawContent.length == 0) {
            return null;
        }
        return parse(rawContent, rows);
    }

    private AchReportDocument parse(byte[] rawContent, List<Map<String, Object>> visibleRows) {
        List<String> lines = new String(rawContent, StandardCharsets.UTF_8)
                .lines()
                .map(String::stripTrailing)
                .filter(line -> !line.isBlank())
                .toList();
        if (lines.isEmpty() || lines.getFirst().charAt(0) != '1') {
            return null;
        }

        Set<String> visibleTraces = visibleSet(visibleRows, "traceNumber");
        Set<String> visibleAccounts = visibleSet(visibleRows, "accountNumber");

        AchFileHeader fileHeader = null;
        List<AchBatch> batches = new ArrayList<>();
        AchBatch currentBatch = null;
        AchEntry currentEntry = null;

        for (String line : lines) {
            char type = line.charAt(0);
            switch (type) {
                case '1' -> fileHeader = parseFileHeader(line);
                case '5' -> {
                    currentBatch = new AchBatch(parseBatchHeader(line), new ArrayList<>());
                    batches.add(currentBatch);
                    currentEntry = null;
                }
                case '6' -> {
                    if (currentBatch == null) {
                        continue;
                    }
                    AchEntry entry = parseEntry(line, currentBatch.header());
                    if (isVisible(entry, visibleTraces, visibleAccounts)) {
                        currentBatch.entries().add(entry);
                        currentEntry = entry;
                    } else {
                        currentEntry = null;
                    }
                }
                case '7' -> {
                    if (currentEntry != null) {
                        String addenda = safeSlice(line, 3, 83).trim();
                        if (!addenda.isBlank()) {
                            currentEntry.addenda().add(addenda);
                        }
                    }
                }
                default -> {
                }
            }
        }

        List<AchBatch> populated = batches.stream().filter(batch -> !batch.entries().isEmpty()).toList();
        if (fileHeader == null || populated.isEmpty()) {
            return null;
        }
        return new AchReportDocument(fileHeader, populated);
    }

    private boolean isVisible(AchEntry entry, Set<String> visibleTraces, Set<String> visibleAccounts) {
        if (visibleTraces.isEmpty() && visibleAccounts.isEmpty()) {
            return true;
        }
        return visibleTraces.contains(entry.traceNumber()) || visibleAccounts.contains(entry.accountNumber());
    }

    private Set<String> visibleSet(List<Map<String, Object>> rows, String key) {
        Set<String> values = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            Object value = row.get(key);
            if (value != null) {
                String text = String.valueOf(value).trim();
                if (!text.isBlank()) {
                    values.add(text);
                }
            }
        }
        return values;
    }

    private AchFileHeader parseFileHeader(String line) {
        return new AchFileHeader(
                safeSlice(line, 3, 13).trim(),
                safeSlice(line, 13, 23).trim(),
                parseFileCreatedAt(safeSlice(line, 23, 29), safeSlice(line, 29, 33)),
                safeSlice(line, 40, 63).trim(),
                safeSlice(line, 63, 86).trim()
        );
    }

    private AchBatchHeader parseBatchHeader(String line) {
        LocalDate effectiveDate = parseAchDate(safeSlice(line, 69, 75));
        return new AchBatchHeader(
                safeSlice(line, 87, 94).trim(),
                safeSlice(line, 4, 20).trim(),
                safeSlice(line, 40, 50).trim(),
                safeSlice(line, 50, 53).trim(),
                safeSlice(line, 53, 63).trim(),
                safeSlice(line, 20, 40).trim(),
                effectiveDate,
                parseSettlementDate(safeSlice(line, 75, 78), effectiveDate),
                safeSlice(line, 79, 87).trim()
        );
    }

    private AchEntry parseEntry(String line, AchBatchHeader header) {
        String transactionCode = safeSlice(line, 1, 3).trim();
        return new AchEntry(
                safeSlice(line, 12, 29).trim(),
                safeSlice(line, 39, 54).trim(),
                safeSlice(line, 54, 76).trim(),
                cents(safeSlice(line, 29, 39)),
                safeSlice(line, 3, 11).trim() + safeSlice(line, 11, 12).trim(),
                safeSlice(line, 79, 94).trim(),
                transactionCode,
                entryType(transactionCode),
                directionSuffix(transactionCode),
                header.entryDescription(),
                new ArrayList<>()
        );
    }

    private PdfPTable originatorTable(AchBatch batch, Font bodyFont) throws DocumentException {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{1f, 1f, 1.2f});
        table.setSpacingBefore(10f);

        table.addCell(blockCell(List.of(
                "Company: " + safe(batch.header().companyName()),
                "Batch Type: " + safe(batch.header().standardEntryClassCode()),
                "Batch: " + safe(batch.header().batchNumber())
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "ID: " + safe(batch.header().companyId()),
                "Entry Desc: " + safe(batch.header().entryDescription()),
                "Disc. Data: " + safe(batch.header().discretionaryData())
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "Originating DFI: " + safe(batch.header().originatingDfi()),
                "Settlement Date: " + formatDisplayDate(batch.header().settlementDate()),
                "Effective Date: " + formatDisplayDate(batch.header().effectiveDate())
        ), bodyFont));
        return table;
    }

    private PdfPTable batchSummaryTable(AchBatch batch, Font bodyFont) throws DocumentException {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{1.1f, 1f, 1f});
        table.setSpacingBefore(8f);

        table.addCell(blockCell(List.of(
                "Company: " + safe(batch.header().companyName()),
                "Company ID: " + safe(batch.header().companyId()),
                "SEC Code: " + safe(batch.header().standardEntryClassCode()),
                "Entry Desc: " + safe(batch.header().entryDescription())
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "Batch Number: " + safe(batch.header().batchNumber()),
                "Originating DFI: " + safe(batch.header().originatingDfi()),
                "Effective Date: " + formatDisplayDate(batch.header().effectiveDate()),
                "Settlement Date: " + formatDisplayDate(batch.header().settlementDate())
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "Transactions: " + batch.entries().size(),
                "Addenda: " + addendaCount(batch),
                "Debit Total: $" + formatMoney(debitTotal(batch)),
                "Credit Total: $" + formatMoney(creditTotal(batch)),
                "Net Amount: $" + formatMoney(creditTotal(batch).subtract(debitTotal(batch)))
        ), bodyFont));
        return table;
    }

    private PdfPTable summaryOverviewTable(List<List<String>> columns, Font bodyFont) throws DocumentException {
        PdfPTable table = new PdfPTable(columns.size());
        table.setWidthPercentage(100f);
        float[] widths = new float[columns.size()];
        for (int index = 0; index < columns.size(); index++) {
            widths[index] = 1f;
        }
        table.setWidths(widths);
        table.setSpacingBefore(10f);
        for (List<String> column : columns) {
            table.addCell(blockCell(column, bodyFont));
        }
        return table;
    }

    private PdfPTable receiverTable(List<AchEntry> entries,
                                    UserContext user,
                                    Font bodyFont,
                                    Font bodyBold) throws DocumentException {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{1.15f, 1f, 1f});
        table.setSpacingBefore(10f);

        table.addCell(labelCell("Receiver", bodyBold));
        table.addCell(labelCell("Payment Detail", bodyBold));
        table.addCell(labelCell("Bank Detail", bodyBold));

        for (AchEntry entry : entries) {
            table.addCell(blockCell(List.of(
                    "Company: " + safe(entry.receiverName()),
                    "Account: " + safe(accountMaskingService.maskAccount(entry.accountNumber(), user)),
                    "ID Number: " + safe(entry.individualId())
            ), bodyFont));
            table.addCell(blockCell(List.of(
                    "Type: " + safe(entry.entryType()),
                    "Entry Desc: " + safe(entry.entryDescription()),
                    "Other Data: " + safe(String.join(" ", entry.addenda()))
            ), bodyFont));
            table.addCell(blockCell(List.of(
                    "Amount: $" + formatMoney(entry.amount()) + " " + entry.directionSuffix(),
                    "Receiving Bank: " + safe(entry.receivingBank()),
                    "Trace Number: " + safe(entry.traceNumber())
            ), bodyFont));
        }

        return table;
    }

    private PdfPCell labelCell(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingBottom(12f);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        return cell;
    }

    private PdfPCell blockCell(List<String> lines, Font font) {
        Paragraph paragraph = new Paragraph();
        paragraph.setLeading(0f, 1.55f);
        for (int index = 0; index < lines.size(); index++) {
            paragraph.add(new Phrase(lines.get(index), font));
            if (index < lines.size() - 1) {
                paragraph.add(Paragraph.getInstance("\n"));
            }
        }
        PdfPCell cell = new PdfPCell(paragraph);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingTop(2f);
        cell.setPaddingBottom(10f);
        cell.setPaddingRight(18f);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        return cell;
    }

    private void addCentered(Document document, String value, Font font, float spacingAfter) throws DocumentException {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        paragraph.setSpacingAfter(spacingAfter);
        document.add(paragraph);
    }

    private void addLeft(Document document, String value, Font font, float spacingAfter) throws DocumentException {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setAlignment(Element.ALIGN_LEFT);
        paragraph.setSpacingAfter(spacingAfter);
        document.add(paragraph);
    }

    private void addSection(Document document, String value, Font font, float spacingBefore) throws DocumentException {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setSpacingBefore(spacingBefore);
        paragraph.setSpacingAfter(10f);
        document.add(paragraph);
    }

    private void addSummaryHeader(Document document,
                                  AchReportDocument ach,
                                  String title,
                                  Font titleFont,
                                  Font companyFont,
                                  Font lineFont) throws DocumentException {
        addCentered(document, title, titleFont, 18f);
        addLeft(document, safe(ach.fileHeader().originName()), companyFont, 12f);
        addLeft(document, "From: " + safe(ach.fileHeader().originRouting()) + " - " + safe(ach.fileHeader().originName()), lineFont, 6f);
        addLeft(document, "To: " + safe(ach.fileHeader().destinationRouting()) + " - " + safe(ach.fileHeader().destinationName()), lineFont, 6f);
        addLeft(document, "File Date and Time: " + formatFileDateTime(ach.fileHeader().createdAt()), lineFont, 16f);
        addLeft(document, "Generated: " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), lineFont, 6f);
    }

    private String pageDate(AchReportDocument reportDocument) {
        LocalDate date = reportDocument.fileHeader().createdAt() == null
                ? LocalDate.now(REPORT_ZONE)
                : reportDocument.fileHeader().createdAt().toLocalDate();
        return PAGE_DATE.format(date);
    }

    private String formatFileDateTime(LocalDateTime value) {
        return value == null ? "" : FILE_DATE_TIME.format(value);
    }

    private String formatDisplayDate(LocalDate value) {
        return value == null ? "" : DISPLAY_DATE.format(value);
    }

    private String formatMoney(BigDecimal amount) {
        return amount == null ? "0.00" : ReportPresentationService.moneyFormat().format(amount);
    }

    private int totalTransactionCount(AchReportDocument ach) {
        return ach.batches().stream().mapToInt(batch -> batch.entries().size()).sum();
    }

    private int totalAddendaCount(AchReportDocument ach) {
        return ach.batches().stream().mapToInt(this::addendaCount).sum();
    }

    private BigDecimal totalDebit(AchReportDocument ach) {
        return ach.batches().stream().map(this::debitTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalCredit(AchReportDocument ach) {
        return ach.batches().stream().map(this::creditTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private int addendaCount(AchBatch batch) {
        return batch.entries().stream().mapToInt(entry -> entry.addenda().size()).sum();
    }

    private BigDecimal debitTotal(AchBatch batch) {
        return totalByDirection(batch, "DR");
    }

    private BigDecimal creditTotal(AchBatch batch) {
        return totalByDirection(batch, "CR");
    }

    private BigDecimal totalByDirection(AchBatch batch, String directionSuffix) {
        return batch.entries().stream()
                .filter(entry -> directionSuffix.equals(entry.directionSuffix()))
                .map(AchEntry::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LocalDateTime parseFileCreatedAt(String rawDate, String rawTime) {
        String date = rawDate == null ? "" : rawDate.trim();
        if (date.length() != 6) {
            return null;
        }
        String time = rawTime == null ? "" : rawTime.trim();
        if (time.isBlank()) {
            time = "0000";
        }
        if (time.length() != 4) {
            time = "0000";
        }
        try {
            int year = 2000 + Integer.parseInt(date.substring(0, 2));
            int month = Integer.parseInt(date.substring(2, 4));
            int day = Integer.parseInt(date.substring(4, 6));
            int hour = Integer.parseInt(time.substring(0, 2));
            int minute = Integer.parseInt(time.substring(2, 4));
            return LocalDateTime.of(year, month, day, hour, minute);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private LocalDate parseAchDate(String rawDate) {
        String date = rawDate == null ? "" : rawDate.trim();
        if (date.length() != 6) {
            return null;
        }
        try {
            int year = 2000 + Integer.parseInt(date.substring(0, 2));
            int month = Integer.parseInt(date.substring(2, 4));
            int day = Integer.parseInt(date.substring(4, 6));
            return LocalDate.of(year, month, day);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private LocalDate parseSettlementDate(String rawJulian, LocalDate fallback) {
        String value = rawJulian == null ? "" : rawJulian.trim();
        if (value.length() != 3 || fallback == null) {
            return fallback;
        }
        try {
            return LocalDate.ofYearDay(fallback.getYear(), Integer.parseInt(value));
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private BigDecimal cents(String raw) {
        String digits = raw == null ? "" : raw.trim();
        if (digits.isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(digits).movePointLeft(2);
    }

    private String entryType(String transactionCode) {
        String bucket = switch (transactionCode.isBlank() ? '0' : transactionCode.charAt(0)) {
            case '2' -> "DDA";
            case '3' -> "Savings";
            case '4' -> "GL";
            case '5' -> "Loan";
            default -> "ACH";
        };
        String action = switch (transactionCode) {
            case "22", "23", "24", "32", "33", "34", "42", "43", "52", "53" -> "Deposit";
            case "27", "28", "29", "37", "38", "39", "47", "48", "49", "55" -> "Payment";
            default -> "Entry";
        };
        return bucket + " - " + action;
    }

    private String directionSuffix(String transactionCode) {
        return switch (transactionCode) {
            case "22", "23", "24", "32", "33", "34", "42", "43", "52", "53" -> "CR";
            case "27", "28", "29", "37", "38", "39", "47", "48", "49", "55" -> "DR";
            default -> "";
        };
    }

    private String safeSlice(String value, int start, int end) {
        if (value == null || start >= value.length()) {
            return "";
        }
        int safeEnd = Math.min(end, value.length());
        return value.substring(start, safeEnd);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private record AchReportDocument(AchFileHeader fileHeader, List<AchBatch> batches) {
    }

    private record AchFileHeader(String destinationRouting,
                                 String originRouting,
                                 LocalDateTime createdAt,
                                 String destinationName,
                                 String originName) {
    }

    private record AchBatchHeader(String batchNumber,
                                  String companyName,
                                  String companyId,
                                  String standardEntryClassCode,
                                  String entryDescription,
                                  String discretionaryData,
                                  LocalDate effectiveDate,
                                  LocalDate settlementDate,
                                  String originatingDfi) {
    }

    private record AchBatch(AchBatchHeader header, List<AchEntry> entries) {
    }

    private record AchEntry(String accountNumber,
                            String individualId,
                            String receiverName,
                            BigDecimal amount,
                            String receivingBank,
                            String traceNumber,
                            String transactionCode,
                            String entryType,
                            String directionSuffix,
                            String entryDescription,
                            List<String> addenda) {
    }

    private static final class AchPageEvent extends PdfPageEventHelper {
        private final String leftHeader;
        private final Font font = new Font(Font.HELVETICA, 12, Font.NORMAL);

        private AchPageEvent(String leftHeader) {
            this.leftHeader = leftHeader;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT, new Phrase(leftHeader, font), document.left(), document.top() + 24f, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT, new Phrase("Page " + writer.getPageNumber(), font), document.right(), document.top() + 24f, 0);
        }
    }
}
