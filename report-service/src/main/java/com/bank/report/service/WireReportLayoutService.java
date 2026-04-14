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
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class WireReportLayoutService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("America/New_York");
    private static final DateTimeFormatter PAGE_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.US);
    private static final DateTimeFormatter REPORT_STAMP = DateTimeFormatter.ofPattern("MM/dd/uuuu HH:mm:ss z", Locale.US);

    private final IntakeReportingClient intakeReportingClient;
    private final AccountMaskingService accountMaskingService;
    private final ObjectMapper objectMapper;

    public WireReportLayoutService(IntakeReportingClient intakeReportingClient,
                                   AccountMaskingService accountMaskingService,
                                   ObjectMapper objectMapper) {
        this.intakeReportingClient = intakeReportingClient;
        this.accountMaskingService = accountMaskingService;
        this.objectMapper = objectMapper;
    }

    public byte[] renderTransactionDetailPdf(String sourceFileId,
                                             List<Map<String, Object>> rows,
                                             UserContext user,
                                             String authorizationHeader) {
        WireReportDocument report = load(sourceFileId, rows, authorizationHeader);
        if (report == null || report.visibleRows().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new WirePageEvent(pageDate(report)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 13, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 13, Font.BOLD);

            addCentered(document, title(report) + " Detail Report", titleFont, 20f);
            addCentered(document, "Wire Payments and Settlement Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), subtitleFont, 28f);

            addSection(document, "PAYMENT OVERVIEW", sectionFont, 24f);
            document.add(summaryGrid(List.of(
                    row(
                            "Message ID: " + safe(report.message().messageId()),
                            "Reference: " + safe(report.message().reference()),
                            "Status: " + safe(report.message().status())
                    ),
                    row(
                            "Amount: $" + formatMoney(report.message().amount()),
                            "Currency: " + safe(report.message().currency()),
                            "Business Function: " + safe(report.message().businessFunctionCode())
                    )
            ), bodyFont));

            addSection(document, "ORIGINATOR", sectionFont, 26f);
            document.add(detailTable(List.of(
                    entry("Name", safe(report.message().originatorName())),
                    entry("Account", accountMaskingService.maskAccount(report.message().originatorAccount(), user)),
                    entry("Sender Name", safe(report.message().senderName()))
            ), bodyFont, bodyBold));

            addSection(document, "BENEFICIARY", sectionFont, 26f);
            document.add(detailTable(List.of(
                    entry("Name", safe(report.message().beneficiaryName())),
                    entry("Account", accountMaskingService.maskAccount(report.message().beneficiaryAccount(), user)),
                    entry("Receiver Name", safe(report.message().receiverName()))
            ), bodyFont, bodyBold));

            addSection(document, "BANK ROUTING", sectionFont, 26f);
            document.add(detailTable(List.of(
                    entry("Sender Bank", safe(report.message().senderBankId())),
                    entry("Receiver Bank", safe(report.message().receiverBankId())),
                    entry("Wire Type", safe(report.message().wireType()))
            ), bodyFont, bodyBold));

            addSection(document, "CONTROL REFERENCES", sectionFont, 26f);
            document.add(detailTable(List.of(
                    entry("IMAD", safe(report.message().imad())),
                    entry("OMAD", safe(report.message().omad())),
                    entry("Source File", safe(report.sourceFileId()))
            ), bodyFont, bodyBold));

            addSection(document, "TRANSACTION SNAPSHOT", sectionFont, 26f);
            document.add(transactionTable(report.visibleRows(), user, bodyFont, bodyBold));

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    public byte[] renderFileSummaryPdf(String sourceFileId,
                                       List<Map<String, Object>> rows,
                                       UserContext user,
                                       String authorizationHeader) {
        WireReportDocument report = load(sourceFileId, rows, authorizationHeader);
        if (report == null || report.visibleRows().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new WirePageEvent(pageDate(report)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 13, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 13, Font.BOLD);

            addCentered(document, title(report) + " File Summary Report", titleFont, 20f);
            addCentered(document, "Wire Payments and Settlement Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), subtitleFont, 28f);

            addSection(document, "FILE OVERVIEW", sectionFont, 24f);
            document.add(summaryGrid(List.of(
                    row(
                            "Source File: " + safe(report.sourceFileId()),
                            "Message Count: " + report.visibleRows().size(),
                            "Total Amount: $" + formatMoney(report.totalAmount())
                    ),
                    row(
                            "Wire Type: " + safe(report.message().wireType()),
                            "Currency: " + safe(report.message().currency()),
                            "Status: " + safe(report.message().status())
                    )
            ), bodyFont));

            addSection(document, "PARTY SUMMARY", sectionFont, 26f);
            document.add(summaryGrid(List.of(
                    row(
                            "Originator: " + safe(report.message().originatorName()),
                            "Beneficiary: " + safe(report.message().beneficiaryName()),
                            "Function Code: " + safe(report.message().businessFunctionCode())
                    ),
                    row(
                            "Originator Account: " + accountMaskingService.maskAccount(report.message().originatorAccount(), user),
                            "Beneficiary Account: " + accountMaskingService.maskAccount(report.message().beneficiaryAccount(), user),
                            "Reference: " + safe(report.message().reference())
                    )
            ), bodyFont));

            addSection(document, "MESSAGE PORTFOLIO", sectionFont, 26f);
            document.add(transactionTable(report.visibleRows(), user, bodyFont, bodyBold));

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    private WireReportDocument load(String sourceFileId,
                                    List<Map<String, Object>> rows,
                                    String authorizationHeader) {
        if (sourceFileId == null || sourceFileId.isBlank()) {
            return null;
        }
        try {
            byte[] rawContent = intakeReportingClient.fetchSourceFileContent(sourceFileId, authorizationHeader);
            if (rawContent == null || rawContent.length == 0) {
                return null;
            }
            Map<String, Object> payload = objectMapper.readValue(rawContent, new TypeReference<>() {});
            WireMessage message = parseMessage(payload);
            if (message == null) {
                return null;
            }
            List<Map<String, Object>> visibleRows = rows == null ? List.of() : rows;
            return new WireReportDocument(sourceFileId, message, visibleRows);
        } catch (Exception ignored) {
            return null;
        }
    }

    private WireMessage parseMessage(Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            return null;
        }
        String wireType = text(payload.getOrDefault("wireType", payload.get("type")));
        String messageId = text(payload.get("messageId"));
        String reference = text(payload.get("reference"));
        String senderBankId = text(payload.get("senderBankId"));
        String receiverBankId = text(payload.get("receiverBankId"));
        if (wireType.isBlank() && messageId.isBlank() && reference.isBlank() && senderBankId.isBlank() && receiverBankId.isBlank()) {
            return null;
        }
        return new WireMessage(
                wireType,
                messageId,
                reference,
                decimal(payload.get("amount")),
                text(payload.getOrDefault("currency", "USD")),
                text(payload.getOrDefault("senderName", payload.get("originatorName"))),
                text(payload.getOrDefault("receiverName", payload.get("beneficiaryName"))),
                text(payload.getOrDefault("originatorName", payload.get("senderName"))),
                text(payload.getOrDefault("originatorAccount", payload.get("accountNumber"))),
                text(payload.getOrDefault("beneficiaryName", payload.get("receiverName"))),
                text(payload.get("beneficiaryAccount")),
                senderBankId,
                receiverBankId,
                text(payload.get("businessFunctionCode")),
                text(payload.getOrDefault("status", "PARSED")),
                text(payload.get("imad")),
                text(payload.get("omad"))
        );
    }

    private PdfPTable detailTable(List<Map.Entry<String, String>> entries, Font bodyFont, Font bodyBold) {
        PdfPTable table = new PdfPTable(2);
        try {
            table.setWidths(new float[]{1.4f, 2.6f});
        } catch (DocumentException ignored) {
            return table;
        }
        table.setWidthPercentage(100f);
        table.setSpacingBefore(6f);
        for (Map.Entry<String, String> entry : entries) {
            table.addCell(labelCell(entry.getKey(), bodyBold));
            table.addCell(valueCell(entry.getValue(), bodyFont));
        }
        return table;
    }

    private PdfPTable summaryGrid(List<List<String>> rows, Font bodyFont) {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100f);
        table.setSpacingBefore(6f);
        for (List<String> row : rows) {
            for (String value : row) {
                PdfPCell cell = new PdfPCell(new Phrase(value, bodyFont));
                cell.setPadding(10f);
                cell.setBorderColor(new java.awt.Color(226, 232, 240));
                cell.setMinimumHeight(36f);
                table.addCell(cell);
            }
        }
        return table;
    }

    private PdfPTable transactionTable(List<Map<String, Object>> rows, UserContext user, Font bodyFont, Font bodyBold) {
        PdfPTable table = new PdfPTable(6);
        try {
            table.setWidths(new float[]{1.5f, 1.7f, 1.6f, 1.8f, 1.6f, 1.4f});
        } catch (DocumentException ignored) {
            return table;
        }
        table.setWidthPercentage(100f);
        table.setSpacingBefore(6f);
        for (String header : List.of("Reference", "Originator", "Beneficiary", "Account", "Amount", "Status")) {
            table.addCell(headerCell(header, bodyBold));
        }
        for (Map<String, Object> row : rows) {
            table.addCell(valueCell(text(row.get("referenceNumber")), bodyFont));
            table.addCell(valueCell(text(row.get("senderName")), bodyFont));
            table.addCell(valueCell(text(row.get("receiverName")), bodyFont));
            table.addCell(valueCell(accountMaskingService.maskAccount(text(row.get("accountNumber")), user), bodyFont));
            table.addCell(valueCell("$" + formatMoney(decimal(row.get("amount"))), bodyFont));
            table.addCell(valueCell(text(row.get("status")), bodyFont));
        }
        return table;
    }

    private PdfPCell headerCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setPadding(8f);
        cell.setBackgroundColor(new java.awt.Color(30, 64, 175));
        cell.setBorderColor(new java.awt.Color(191, 219, 254));
        return cell;
    }

    private PdfPCell labelCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(8f);
        cell.setBackgroundColor(new java.awt.Color(248, 250, 252));
        cell.setBorderColor(new java.awt.Color(226, 232, 240));
        return cell;
    }

    private PdfPCell valueCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(safe(text), font));
        cell.setPadding(8f);
        cell.setBorderColor(new java.awt.Color(226, 232, 240));
        return cell;
    }

    private void addCentered(Document document, String text, Font font, float spacingAfter) throws DocumentException {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        paragraph.setSpacingAfter(spacingAfter);
        document.add(paragraph);
    }

    private void addSection(Document document, String text, Font font, float spacingBefore) throws DocumentException {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setSpacingBefore(spacingBefore);
        paragraph.setSpacingAfter(8f);
        document.add(paragraph);
    }

    private String title(WireReportDocument report) {
        String wireType = safe(report.message().wireType()).trim();
        return wireType.isBlank() ? "Wire Transfer" : wireType + " Transfer";
    }

    private LocalDate pageDate(WireReportDocument report) {
        return Instant.now().atZone(REPORT_ZONE).toLocalDate();
    }

    private List<String> row(String left, String center, String right) {
        List<String> row = new ArrayList<>(3);
        row.add(left);
        row.add(center);
        row.add(right);
        return row;
    }

    private Map.Entry<String, String> entry(String key, String value) {
        return new LinkedHashMap.SimpleEntry<>(key, value);
    }

    private String formatMoney(BigDecimal amount) {
        return amount == null ? "0.00" : ReportPresentationService.moneyFormat().format(amount);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private BigDecimal decimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return BigDecimal.ZERO;
        }
    }

    private record WireReportDocument(String sourceFileId, WireMessage message, List<Map<String, Object>> visibleRows) {
        BigDecimal totalAmount() {
            return visibleRows.stream()
                    .map(row -> row.get("amount"))
                    .map(value -> {
                        try {
                            return new BigDecimal(String.valueOf(value));
                        } catch (Exception ignored) {
                            return BigDecimal.ZERO;
                        }
                    })
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    private record WireMessage(String wireType,
                               String messageId,
                               String reference,
                               BigDecimal amount,
                               String currency,
                               String senderName,
                               String receiverName,
                               String originatorName,
                               String originatorAccount,
                               String beneficiaryName,
                               String beneficiaryAccount,
                               String senderBankId,
                               String receiverBankId,
                               String businessFunctionCode,
                               String status,
                               String imad,
                               String omad) {
    }

    private static class WirePageEvent extends PdfPageEventHelper {
        private final String reportDate;

        private WirePageEvent(LocalDate date) {
            this.reportDate = date == null ? "" : PAGE_DATE.format(date);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            Font font = new Font(Font.HELVETICA, 12, Font.NORMAL);
            Rectangle page = document.getPageSize();
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT, new Phrase(reportDate, font), page.getLeft(12f), page.getTop(20f), 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT, new Phrase("Page " + writer.getPageNumber(), font), page.getRight(12f), page.getTop(20f), 0);
        }
    }
}
