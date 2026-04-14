package com.bank.report.service;

import com.bank.report.integration.intake.IntakeReportingClient;
import com.bank.report.security.UserContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class RtpReportLayoutService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("America/New_York");
    private static final DateTimeFormatter PAGE_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.US);
    private static final DateTimeFormatter REPORT_STAMP = DateTimeFormatter.ofPattern("MM/dd/uuuu HH:mm:ss z", Locale.US);

    private final IntakeReportingClient intakeReportingClient;
    private final AccountMaskingService accountMaskingService;
    private final ObjectMapper objectMapper;

    public RtpReportLayoutService(IntakeReportingClient intakeReportingClient,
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
        RtpReportDocument report = load(sourceFileId, rows, authorizationHeader);
        if (report == null || report.messages().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new RtpPageEvent(pageDate()));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 12, Font.BOLD);

            addCentered(document, "RTP Detail Report", titleFont, 20f);
            addCentered(document, "Real-Time Payments Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), subtitleFont, 28f);

            addSection(document, "RTP FILE OVERVIEW", sectionFont, 24f);
            document.add(detailTable(List.of(
                    entry("Source File", sourceFileId),
                    entry("Message Count", String.valueOf(report.messages().size())),
                    entry("Total Amount", "$" + formatMoney(report.totalAmount())),
                    entry("Currency Mix", report.currencyMix())
            ), bodyFont, bodyBold));

            for (int index = 0; index < report.messages().size(); index++) {
                RtpMessage message = report.messages().get(index);
                addSection(document, "RTP MESSAGE " + (index + 1), sectionFont, 28f);
                document.add(detailTable(List.of(
                        entry("Message ID", message.messageId()),
                        entry("Reference", message.reference()),
                        entry("End To End ID", message.endToEndId()),
                        entry("Request For Payment ID", message.requestForPaymentId()),
                        entry("Sender", message.senderName()),
                        entry("Receiver", message.receiverName()),
                        entry("Debtor", message.debtorName()),
                        entry("Debtor Account", accountMaskingService.maskAccount(message.debtorAccount(), user)),
                        entry("Creditor", message.creditorName()),
                        entry("Creditor Account", accountMaskingService.maskAccount(message.creditorAccount(), user)),
                        entry("Settlement Method", message.settlementMethod()),
                        entry("Clearing Reference", message.clearingSystemReference()),
                        entry("Remittance", message.remittanceInformation()),
                        entry("Status", message.status()),
                        entry("Amount", "$" + formatMoney(message.amount())),
                        entry("Currency", message.currency())
                ), bodyFont, bodyBold));
            }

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
        RtpReportDocument report = load(sourceFileId, rows, authorizationHeader);
        if (report == null || report.messages().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new RtpPageEvent(pageDate()));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 12, Font.BOLD);

            addCentered(document, "RTP File Summary Report", titleFont, 20f);
            addCentered(document, "Real-Time Payments Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), subtitleFont, 28f);

            addSection(document, "FILE OVERVIEW", sectionFont, 24f);
            document.add(detailTable(List.of(
                    entry("Source File", sourceFileId),
                    entry("Message Count", String.valueOf(report.messages().size())),
                    entry("Total Amount", "$" + formatMoney(report.totalAmount())),
                    entry("Settled Messages", String.valueOf(report.messages().stream().filter(message -> "SETTLED".equalsIgnoreCase(message.status())).count())),
                    entry("Currency Mix", report.currencyMix()),
                    entry("Settlement Methods", report.settlementMethods())
            ), bodyFont, bodyBold));

            addSection(document, "MESSAGE PORTFOLIO", sectionFont, 28f);
            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100f);
            table.setWidths(new float[]{2.2f, 2.0f, 1.4f, 1.3f, 1.6f, 2.1f});
            for (String header : List.of("Reference", "Receiver", "Amount", "Currency", "Status", "Clearing Ref")) {
                table.addCell(headerCell(header, bodyBold));
            }
            for (RtpMessage message : report.messages()) {
                table.addCell(valueCell(message.reference(), bodyFont));
                table.addCell(valueCell(message.receiverName(), bodyFont));
                table.addCell(valueCell("$" + formatMoney(message.amount()), bodyFont));
                table.addCell(valueCell(message.currency(), bodyFont));
                table.addCell(valueCell(message.status(), bodyFont));
                table.addCell(valueCell(message.clearingSystemReference(), bodyFont));
            }
            document.add(table);

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    private RtpReportDocument load(String sourceFileId,
                                   List<Map<String, Object>> rows,
                                   String authorizationHeader) {
        if (sourceFileId == null || sourceFileId.isBlank()) {
            return null;
        }
        try {
            byte[] rawContent = intakeReportingClient.fetchSourceFileContent(sourceFileId, authorizationHeader);
            if (rawContent == null || rawContent.length == 0 || rawContent[0] != '[') {
                return null;
            }
            List<Map<String, Object>> payload = objectMapper.readValue(rawContent, new TypeReference<>() {});
            List<RtpMessage> messages = payload.stream().map(this::toMessage).toList();
            if (messages.stream().allMatch(message -> isBlank(message.messageId()) && isBlank(message.reference()))) {
                return null;
            }
            return new RtpReportDocument(sourceFileId, messages);
        } catch (Exception ignored) {
            return null;
        }
    }

    private RtpMessage toMessage(Map<String, Object> payload) {
        return new RtpMessage(
                text(payload.get("messageId")),
                text(payload.getOrDefault("reference", payload.get("messageId"))),
                text(payload.getOrDefault("endToEndId", payload.get("reference"))),
                text(payload.get("requestForPaymentId")),
                decimal(payload.get("amount")),
                text(payload.getOrDefault("currency", "USD")),
                text(payload.getOrDefault("senderName", payload.get("debtorName"))),
                text(payload.getOrDefault("receiverName", payload.get("creditorName"))),
                text(payload.getOrDefault("debtorName", payload.get("senderName"))),
                text(payload.getOrDefault("debtorAccount", payload.get("accountNumber"))),
                text(payload.getOrDefault("creditorName", payload.get("receiverName"))),
                text(payload.get("creditorAccount")),
                text(payload.get("settlementMethod")),
                text(payload.get("clearingSystemReference")),
                text(payload.getOrDefault("remittanceInformation", payload.get("remittance"))),
                text(payload.getOrDefault("status", "PARSED"))
        );
    }

    private PdfPTable detailTable(List<Map.Entry<String, String>> entries, Font bodyFont, Font bodyBold) {
        PdfPTable table = new PdfPTable(2);
        try {
            table.setWidths(new float[]{1.6f, 2.6f});
        } catch (DocumentException ignored) {
            return table;
        }
        table.setWidthPercentage(100f);
        table.setSpacingBefore(8f);
        table.setSpacingAfter(6f);
        for (Map.Entry<String, String> entry : entries) {
            table.addCell(labelCell(entry.getKey(), bodyBold));
            table.addCell(valueCell(entry.getValue(), bodyFont));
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

    private String pageDate() {
        return PAGE_DATE.format(LocalDate.now(REPORT_ZONE));
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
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

    private Map.Entry<String, String> entry(String key, String value) {
        return new LinkedHashMap.SimpleEntry<>(key, safe(value));
    }

    private String formatMoney(BigDecimal amount) {
        return amount == null ? "0.00" : ReportPresentationService.moneyFormat().format(amount);
    }

    private record RtpReportDocument(String sourceFileId, List<RtpMessage> messages) {
        BigDecimal totalAmount() {
            return messages.stream().map(RtpMessage::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        String currencyMix() {
            return messages.stream().map(RtpMessage::currency).distinct().reduce((left, right) -> left + ", " + right).orElse("USD");
        }

        String settlementMethods() {
            return messages.stream().map(RtpMessage::settlementMethod).filter(value -> value != null && !value.isBlank()).distinct().reduce((left, right) -> left + ", " + right).orElse("-");
        }
    }

    private record RtpMessage(
            String messageId,
            String reference,
            String endToEndId,
            String requestForPaymentId,
            BigDecimal amount,
            String currency,
            String senderName,
            String receiverName,
            String debtorName,
            String debtorAccount,
            String creditorName,
            String creditorAccount,
            String settlementMethod,
            String clearingSystemReference,
            String remittanceInformation,
            String status) {
    }

    private static class RtpPageEvent extends PdfPageEventHelper {
        private final String reportDate;

        private RtpPageEvent(String reportDate) {
            this.reportDate = reportDate;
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
