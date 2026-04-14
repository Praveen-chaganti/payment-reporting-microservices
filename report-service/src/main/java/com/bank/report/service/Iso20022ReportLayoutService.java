package com.bank.report.service;

import com.bank.report.integration.intake.IntakeReportingClient;
import com.bank.report.security.UserContext;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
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
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class Iso20022ReportLayoutService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("America/New_York");
    private static final DateTimeFormatter PAGE_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.US);
    private static final DateTimeFormatter REPORT_STAMP = DateTimeFormatter.ofPattern("MM/dd/uuuu HH:mm:ss z", Locale.US);

    private final IntakeReportingClient intakeReportingClient;
    private final AccountMaskingService accountMaskingService;

    public Iso20022ReportLayoutService(IntakeReportingClient intakeReportingClient,
                                       AccountMaskingService accountMaskingService) {
        this.intakeReportingClient = intakeReportingClient;
        this.accountMaskingService = accountMaskingService;
    }

    public byte[] renderTransactionDetailPdf(String sourceFileId,
                                             UserContext user,
                                             String authorizationHeader) {
        IsoReportDocument report = load(sourceFileId, authorizationHeader);
        if (report == null || report.paymentInfos().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new IsoPageEvent(pageDate(report)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font subsectionFont = new Font(Font.HELVETICA, 15, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 12, Font.BOLD);

            addCentered(document, reportTitle(report, "Detail Report"), titleFont, 20f);
            addCentered(document, "ISO 20022 Payment and Remittance Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), subtitleFont, 28f);

            addSection(document, "MESSAGE HEADER", sectionFont, 24f);
            document.add(detailTable(List.of(
                    entry("Source File", safe(report.sourceFileId())),
                    entry("Message Type", safe(report.messageTypeLabel())),
                    entry("Message ID", safe(report.messageId())),
                    entry("Created At", safe(report.createdDateTime())),
                    entry("Initiating Party", safe(report.initiatingPartyName())),
                    entry("Initiating Party ID", safe(report.initiatingPartyId())),
                    entry("Transactions", safe(report.numberOfTransactions())),
                    entry("Control Sum", report.controlSum() == null ? "" : "$" + formatMoney(report.controlSum()))
            ), bodyFont, bodyBold));

            for (IsoPaymentInfo paymentInfo : report.paymentInfos()) {
                addSection(document, "PAYMENT INSTRUCTION", sectionFont, 28f);
                document.add(detailTable(List.of(
                        entry("Payment Info ID", safe(paymentInfo.paymentInfoId())),
                        entry("Payment Method", safe(paymentInfo.paymentMethod())),
                        entry("Batch Booking", safe(paymentInfo.batchBooking())),
                        entry("Execution Date", safe(paymentInfo.requestedExecutionDate())),
                        entry("Debtor", safe(paymentInfo.debtorName())),
                        entry("Debtor Account", accountMaskingService.maskAccount(paymentInfo.debtorAccount(), user)),
                        entry("Debtor Bank BIC", safe(paymentInfo.debtorBankBic())),
                        entry("Debtor Bank ID", safe(paymentInfo.debtorBankMemberId())),
                        entry("Service Level", safe(paymentInfo.serviceLevel())),
                        entry("Category Purpose", safe(paymentInfo.categoryPurpose())),
                        entry("Charge Bearer", safe(paymentInfo.chargeBearer())),
                        entry("Control Sum", paymentInfo.controlSum() == null ? "" : "$" + formatMoney(paymentInfo.controlSum()))
                ), bodyFont, bodyBold));

                int transferIndex = 1;
                for (IsoTransfer transfer : paymentInfo.transfers()) {
                    addSection(document, "BENEFICIARY TRANSFER " + transferIndex, subsectionFont, 22f);
                    document.add(detailTable(List.of(
                            entry("Instruction ID", safe(transfer.instructionId())),
                            entry("End To End ID", safe(transfer.endToEndId())),
                            entry("Beneficiary", safe(transfer.creditorName())),
                            entry("Beneficiary ID", safe(transfer.creditorId())),
                            entry("Beneficiary Account", accountMaskingService.maskAccount(transfer.creditorAccount(), user)),
                            entry("Beneficiary Bank BIC", safe(transfer.creditorBankBic())),
                            entry("Beneficiary Bank ID", safe(transfer.creditorBankMemberId())),
                            entry("Amount", transfer.amount() == null ? "" : "$" + formatMoney(transfer.amount())),
                            entry("Currency", safe(transfer.currency())),
                            entry("Purpose", safe(transfer.purposeCode())),
                            entry("Remittance", safe(transfer.remittance()))
                    ), bodyFont, bodyBold));
                    transferIndex++;
                }
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    public byte[] renderFileSummaryPdf(String sourceFileId,
                                       UserContext user,
                                       String authorizationHeader) {
        IsoReportDocument report = load(sourceFileId, authorizationHeader);
        if (report == null || report.paymentInfos().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new IsoPageEvent(pageDate(report)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 12, Font.BOLD);

            addCentered(document, reportTitle(report, "File Summary Report"), titleFont, 20f);
            addCentered(document, "ISO 20022 Payment and Remittance Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), subtitleFont, 28f);

            addSection(document, "FILE OVERVIEW", sectionFont, 24f);
            document.add(detailTable(List.of(
                    entry("Source File", safe(report.sourceFileId())),
                    entry("Message Type", safe(report.messageTypeLabel())),
                    entry("Message ID", safe(report.messageId())),
                    entry("Created At", safe(report.createdDateTime())),
                    entry("Initiating Party", safe(report.initiatingPartyName())),
                    entry("Instructions", String.valueOf(report.paymentInfos().size())),
                    entry("Transactions", safe(report.numberOfTransactions())),
                    entry("Control Sum", report.controlSum() == null ? "" : "$" + formatMoney(report.controlSum()))
            ), bodyFont, bodyBold));

            addSection(document, "PAYMENT INSTRUCTION PORTFOLIO", sectionFont, 28f);
            for (IsoPaymentInfo paymentInfo : report.paymentInfos()) {
                document.add(detailTable(List.of(
                        entry("Payment Info ID", safe(paymentInfo.paymentInfoId())),
                        entry("Debtor", safe(paymentInfo.debtorName())),
                        entry("Debtor Account", accountMaskingService.maskAccount(paymentInfo.debtorAccount(), user)),
                        entry("Execution Date", safe(paymentInfo.requestedExecutionDate())),
                        entry("Transaction Count", String.valueOf(paymentInfo.transfers().size())),
                        entry("Control Sum", paymentInfo.controlSum() == null ? "" : "$" + formatMoney(paymentInfo.controlSum())),
                        entry("Service Level", safe(paymentInfo.serviceLevel())),
                        entry("Category Purpose", safe(paymentInfo.categoryPurpose()))
                ), bodyFont, bodyBold));
            }

            addSection(document, "BENEFICIARY DIRECTORY", sectionFont, 28f);
            for (IsoPaymentInfo paymentInfo : report.paymentInfos()) {
                for (IsoTransfer transfer : paymentInfo.transfers()) {
                    document.add(detailTable(List.of(
                            entry("Beneficiary", safe(transfer.creditorName())),
                            entry("Beneficiary ID", safe(transfer.creditorId())),
                            entry("Beneficiary Account", accountMaskingService.maskAccount(transfer.creditorAccount(), user)),
                            entry("Reference", safe(transfer.endToEndId())),
                            entry("Amount", transfer.amount() == null ? "" : "$" + formatMoney(transfer.amount())),
                            entry("Purpose", safe(transfer.purposeCode()))
                    ), bodyFont, bodyBold));
                }
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    public byte[] renderBatchSummaryPdf(String sourceFileId,
                                        UserContext user,
                                        String authorizationHeader) {
        IsoReportDocument report = load(sourceFileId, authorizationHeader);
        if (report == null || report.paymentInfos().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new IsoPageEvent(pageDate(report)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 16, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 12, Font.BOLD);

            addCentered(document, reportTitle(report, "Batch Summary Report"), titleFont, 20f);
            addCentered(document, "ISO 20022 Payment and Remittance Reports " + REPORT_STAMP.format(Instant.now().atZone(REPORT_ZONE)), subtitleFont, 28f);

            addSection(document, "MESSAGE HEADER", sectionFont, 24f);
            document.add(detailTable(List.of(
                    entry("Message ID", safe(report.messageId())),
                    entry("Initiating Party", safe(report.initiatingPartyName())),
                    entry("Transactions", safe(report.numberOfTransactions())),
                    entry("Control Sum", report.controlSum() == null ? "" : "$" + formatMoney(report.controlSum()))
            ), bodyFont, bodyBold));

            for (IsoPaymentInfo paymentInfo : report.paymentInfos()) {
                addSection(document, "PAYMENT INSTRUCTION SNAPSHOT", sectionFont, 28f);
                document.add(detailTable(List.of(
                        entry("Payment Info ID", safe(paymentInfo.paymentInfoId())),
                        entry("Payment Method", safe(paymentInfo.paymentMethod())),
                        entry("Execution Date", safe(paymentInfo.requestedExecutionDate())),
                        entry("Debtor", safe(paymentInfo.debtorName())),
                        entry("Debtor Bank", safe(paymentInfo.debtorBankBic())),
                        entry("Transaction Count", String.valueOf(paymentInfo.transfers().size())),
                        entry("Control Sum", paymentInfo.controlSum() == null ? "" : "$" + formatMoney(paymentInfo.controlSum())),
                        entry("Charge Bearer", safe(paymentInfo.chargeBearer()))
                ), bodyFont, bodyBold));

                PdfPTable transferTable = new PdfPTable(4);
                transferTable.setWidthPercentage(100f);
                transferTable.setSpacingBefore(8f);
                transferTable.setWidths(new float[]{2.4f, 2.4f, 1.4f, 1.1f});
                transferTable.addCell(headerCell("Beneficiary", bodyBold));
                transferTable.addCell(headerCell("Reference", bodyBold));
                transferTable.addCell(headerCell("Amount", bodyBold));
                transferTable.addCell(headerCell("Currency", bodyBold));
                for (IsoTransfer transfer : paymentInfo.transfers()) {
                    transferTable.addCell(valueCell(safe(transfer.creditorName()), bodyFont));
                    transferTable.addCell(valueCell(safe(transfer.endToEndId()), bodyFont));
                    transferTable.addCell(valueCell(transfer.amount() == null ? "" : "$" + formatMoney(transfer.amount()), bodyFont));
                    transferTable.addCell(valueCell(safe(transfer.currency()), bodyFont));
                }
                document.add(transferTable);
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    private IsoReportDocument load(String sourceFileId, String authorizationHeader) {
        if (sourceFileId == null || sourceFileId.isBlank()) {
            return null;
        }
        try {
            byte[] rawContent = intakeReportingClient.fetchSourceFileContent(sourceFileId, authorizationHeader);
            if (rawContent == null || rawContent.length == 0) {
                return null;
            }
            return parse(sourceFileId, rawContent);
        } catch (Exception ignored) {
            return null;
        }
    }

    private IsoReportDocument parse(String sourceFileId, byte[] rawContent) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        org.w3c.dom.Document xml = factory.newDocumentBuilder()
                .parse(new InputSource(new StringReader(new String(rawContent, StandardCharsets.UTF_8))));

        org.w3c.dom.Element root = xml.getDocumentElement();
        org.w3c.dom.Element businessRoot = firstChild(root);
        if (businessRoot == null) {
            return null;
        }

        String businessType = localName(businessRoot);
        return switch (businessType) {
            case "CstmrCdtTrfInitn" -> parsePain(sourceFileId, businessRoot);
            case "FIToFICstmrCdtTrf" -> parsePacs(sourceFileId, businessRoot);
            case "BkToCstmrStmt" -> parseCamt(sourceFileId, businessRoot);
            default -> null;
        };
    }

    private IsoReportDocument parsePain(String sourceFileId, org.w3c.dom.Element businessRoot) {
        org.w3c.dom.Element groupHeader = firstChild(businessRoot, "GrpHdr");
        List<IsoPaymentInfo> paymentInfos = children(businessRoot, "PmtInf").stream()
                .map(this::parsePaymentInfo)
                .filter(info -> !info.transfers().isEmpty())
                .toList();
        if (paymentInfos.isEmpty()) {
            return null;
        }

        return new IsoReportDocument(
                sourceFileId,
                "ISO 20022 Payment Initiation",
                text(groupHeader, "MsgId"),
                text(groupHeader, "CreDtTm"),
                text(groupHeader, "NbOfTxs"),
                decimal(text(groupHeader, "CtrlSum")),
                text(groupHeader, "InitgPty", "Nm"),
                text(groupHeader, "InitgPty", "Id", "OrgId", "Othr", "Id"),
                paymentInfos
        );
    }

    private IsoReportDocument parsePacs(String sourceFileId, org.w3c.dom.Element businessRoot) {
        List<IsoTransfer> transfers = children(businessRoot, "CdtTrfTxInf").stream()
                .map(this::parsePacsTransfer)
                .filter(transfer -> !isBlank(transfer.instructionId()) || !isBlank(transfer.creditorName()))
                .toList();
        if (transfers.isEmpty()) {
            return null;
        }

        IsoPaymentInfo paymentInfo = new IsoPaymentInfo(
                "PACS-SNAPSHOT",
                "TRF",
                "",
                "",
                text(firstChild(businessRoot, "CdtTrfTxInf"), "Nm"),
                text(firstChild(businessRoot, "CdtTrfTxInf"), "IBAN"),
                "",
                "",
                "FI_TO_FI",
                "",
                "",
                transfers.stream().map(IsoTransfer::amount).reduce(BigDecimal.ZERO, BigDecimal::add),
                transfers
        );

        return new IsoReportDocument(
                sourceFileId,
                "ISO 20022 FI Credit Transfer",
                text(firstChild(businessRoot, "GrpHdr"), "MsgId"),
                "",
                String.valueOf(transfers.size()),
                transfers.stream().map(IsoTransfer::amount).reduce(BigDecimal.ZERO, BigDecimal::add),
                text(firstChild(businessRoot, "CdtTrfTxInf"), "Nm"),
                "",
                List.of(paymentInfo)
        );
    }

    private IsoReportDocument parseCamt(String sourceFileId, org.w3c.dom.Element businessRoot) {
        org.w3c.dom.Element statement = firstChild(businessRoot, "Stmt");
        List<IsoTransfer> transfers = children(statement, "Ntry").stream()
                .map(this::parseCamtEntry)
                .filter(transfer -> !isBlank(transfer.endToEndId()) || !isBlank(transfer.creditorName()))
                .toList();
        if (transfers.isEmpty()) {
            return null;
        }

        IsoPaymentInfo paymentInfo = new IsoPaymentInfo(
                "CAMT-STATEMENT",
                "STM",
                "",
                "",
                text(statement, "Nm"),
                text(statement, "IBAN"),
                "",
                "",
                "STATEMENT",
                "",
                "",
                transfers.stream().map(IsoTransfer::amount).reduce(BigDecimal.ZERO, BigDecimal::add),
                transfers
        );

        return new IsoReportDocument(
                sourceFileId,
                "ISO 20022 Cash Statement",
                text(statement, "Id"),
                "",
                String.valueOf(transfers.size()),
                transfers.stream().map(IsoTransfer::amount).reduce(BigDecimal.ZERO, BigDecimal::add),
                text(statement, "Nm"),
                "",
                List.of(paymentInfo)
        );
    }

    private IsoPaymentInfo parsePaymentInfo(org.w3c.dom.Element paymentInfo) {
        List<IsoTransfer> transfers = children(paymentInfo, "CdtTrfTxInf").stream()
                .map(this::parseTransfer)
                .filter(transfer -> !isBlank(transfer.endToEndId()) || !isBlank(transfer.creditorName()))
                .toList();

        return new IsoPaymentInfo(
                text(paymentInfo, "PmtInfId"),
                text(paymentInfo, "PmtMtd"),
                text(paymentInfo, "BtchBookg"),
                text(paymentInfo, "ReqdExctnDt", "Dt"),
                text(paymentInfo, "Dbtr", "Nm"),
                text(paymentInfo, "DbtrAcct", "Id", "IBAN"),
                text(paymentInfo, "DbtrAgt", "FinInstnId", "BICFI"),
                text(paymentInfo, "DbtrAgt", "FinInstnId", "ClrSysMmbId", "MmbId"),
                text(paymentInfo, "PmtTpInf", "SvcLvl", "Cd"),
                text(paymentInfo, "PmtTpInf", "CtgyPurp", "Cd"),
                text(paymentInfo, "ChrgBr"),
                decimal(text(paymentInfo, "CtrlSum")),
                transfers
        );
    }

    private IsoTransfer parseTransfer(org.w3c.dom.Element transfer) {
        String currency = attr(firstChild(transfer, "Amt", "InstdAmt"), "Ccy");
        if (isBlank(currency)) {
            currency = "USD";
        }
        return new IsoTransfer(
                text(transfer, "PmtId", "InstrId"),
                text(transfer, "PmtId", "EndToEndId"),
                decimal(text(transfer, "Amt", "InstdAmt")),
                currency,
                text(transfer, "Cdtr", "Nm"),
                text(transfer, "Cdtr", "Id", "OrgId", "Othr", "Id"),
                text(transfer, "CdtrAcct", "Id", "IBAN"),
                text(transfer, "CdtrAgt", "FinInstnId", "BICFI"),
                text(transfer, "CdtrAgt", "FinInstnId", "ClrSysMmbId", "MmbId"),
                text(transfer, "Purp", "Cd"),
                text(transfer, "RmtInf", "Ustrd")
        );
    }

    private IsoTransfer parsePacsTransfer(org.w3c.dom.Element transfer) {
        return new IsoTransfer(
                text(transfer, "InstrId"),
                text(transfer, "InstrId"),
                decimal(text(transfer, "InstdAmt")),
                "USD",
                secondName(transfer),
                "",
                text(transfer, "IBAN"),
                "",
                "",
                "",
                ""
        );
    }

    private IsoTransfer parseCamtEntry(org.w3c.dom.Element entry) {
        return new IsoTransfer(
                text(entry, "AcctSvcrRef"),
                text(entry, "AcctSvcrRef"),
                decimal(text(entry, "Amt")),
                "USD",
                secondName(entry),
                "",
                text(entry, "IBAN"),
                "",
                "",
                "",
                ""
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

    private PdfPCell labelCell(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingTop(4f);
        cell.setPaddingBottom(6f);
        return cell;
    }

    private PdfPCell valueCell(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingTop(4f);
        cell.setPaddingBottom(6f);
        return cell;
    }

    private PdfPCell headerCell(String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setPadding(7f);
        cell.setBackgroundColor(new java.awt.Color(232, 240, 255));
        cell.setBorderColor(new java.awt.Color(180, 196, 230));
        return cell;
    }

    private void addSection(Document document, String value, Font font, float spacingBefore) throws DocumentException {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setSpacingBefore(spacingBefore);
        paragraph.setSpacingAfter(8f);
        document.add(paragraph);
    }

    private void addCentered(Document document, String value, Font font, float spacingAfter) throws DocumentException {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setAlignment(com.lowagie.text.Element.ALIGN_CENTER);
        paragraph.setSpacingAfter(spacingAfter);
        document.add(paragraph);
    }

    private String reportTitle(IsoReportDocument report, String suffix) {
        return report.messageTypeLabel() + " " + suffix;
    }

    private String pageDate(IsoReportDocument report) {
        LocalDate date = parseDate(report.createdDateTime());
        return PAGE_DATE.format(date == null ? LocalDate.now(REPORT_ZONE) : date);
    }

    private LocalDate parseDate(String value) {
        try {
            return OffsetDateTime.parse(value).atZoneSameInstant(REPORT_ZONE).toLocalDate();
        } catch (Exception ignored) {
            return null;
        }
    }

    private Map.Entry<String, String> entry(String key, String value) {
        return Map.entry(key, safe(value));
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String formatMoney(BigDecimal value) {
        return value == null ? "0.00" : ReportPresentationService.moneyFormat().format(value);
    }

    private String text(org.w3c.dom.Element parent, String... path) {
        org.w3c.dom.Element current = parent;
        for (String part : path) {
            current = firstChild(current, part);
            if (current == null) {
                return "";
            }
        }
        return current.getTextContent() == null ? "" : current.getTextContent().trim();
    }

    private String secondName(org.w3c.dom.Element parent) {
        List<org.w3c.dom.Element> names = children(parent, "Nm");
        if (names.size() > 1 && names.get(1).getTextContent() != null) {
            return names.get(1).getTextContent().trim();
        }
        if (!names.isEmpty() && names.getFirst().getTextContent() != null) {
            return names.getFirst().getTextContent().trim();
        }
        return "";
    }

    private String attr(org.w3c.dom.Element element, String name) {
        if (element == null || name == null) {
            return "";
        }
        return element.hasAttribute(name) ? element.getAttribute(name).trim() : "";
    }

    private org.w3c.dom.Element firstChild(org.w3c.dom.Element parent) {
        if (parent == null) {
            return null;
        }
        NodeList nodeList = parent.getChildNodes();
        for (int index = 0; index < nodeList.getLength(); index++) {
            Node child = nodeList.item(index);
            if (child instanceof org.w3c.dom.Element element) {
                return element;
            }
        }
        return null;
    }

    private org.w3c.dom.Element firstChild(org.w3c.dom.Element parent, String... path) {
        org.w3c.dom.Element current = parent;
        for (String part : path) {
            if (current == null) {
                return null;
            }
            org.w3c.dom.Element next = null;
            NodeList nodeList = current.getChildNodes();
            for (int index = 0; index < nodeList.getLength(); index++) {
                Node child = nodeList.item(index);
                if (child instanceof org.w3c.dom.Element element && part.equals(localName(element))) {
                    next = element;
                    break;
                }
            }
            current = next;
        }
        return current;
    }

    private List<org.w3c.dom.Element> children(org.w3c.dom.Element parent, String localName) {
        List<org.w3c.dom.Element> elements = new ArrayList<>();
        if (parent == null) {
            return elements;
        }
        NodeList nodeList = parent.getChildNodes();
        for (int index = 0; index < nodeList.getLength(); index++) {
            Node child = nodeList.item(index);
            if (child instanceof org.w3c.dom.Element element && localName.equals(localName(element))) {
                elements.add(element);
            }
        }
        return elements;
    }

    private String localName(org.w3c.dom.Element element) {
        return element.getLocalName() == null ? element.getNodeName() : element.getLocalName();
    }

    private BigDecimal decimal(String value) {
        try {
            return isBlank(value) ? null : new BigDecimal(value.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static class IsoPageEvent extends PdfPageEventHelper {
        private final String pageDate;

        private IsoPageEvent(String pageDate) {
            this.pageDate = pageDate;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            Font headerFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
            ColumnText.showTextAligned(canvas, com.lowagie.text.Element.ALIGN_LEFT, new Phrase(pageDate, headerFont), document.left(), document.top() + 18f, 0f);
            ColumnText.showTextAligned(canvas, com.lowagie.text.Element.ALIGN_RIGHT, new Phrase("Page " + writer.getPageNumber(), headerFont), document.right(), document.top() + 18f, 0f);
        }
    }

    private record IsoReportDocument(
            String sourceFileId,
            String messageTypeLabel,
            String messageId,
            String createdDateTime,
            String numberOfTransactions,
            BigDecimal controlSum,
            String initiatingPartyName,
            String initiatingPartyId,
            List<IsoPaymentInfo> paymentInfos) {
    }

    private record IsoPaymentInfo(
            String paymentInfoId,
            String paymentMethod,
            String batchBooking,
            String requestedExecutionDate,
            String debtorName,
            String debtorAccount,
            String debtorBankBic,
            String debtorBankMemberId,
            String serviceLevel,
            String categoryPurpose,
            String chargeBearer,
            BigDecimal controlSum,
            List<IsoTransfer> transfers) {
    }

    private record IsoTransfer(
            String instructionId,
            String endToEndId,
            BigDecimal amount,
            String currency,
            String creditorName,
            String creditorId,
            String creditorAccount,
            String creditorBankBic,
            String creditorBankMemberId,
            String purposeCode,
            String remittance) {
    }
}
