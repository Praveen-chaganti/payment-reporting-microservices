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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class BaiReportLayoutService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("America/New_York");
    private static final DateTimeFormatter PAGE_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.US);
    private static final DateTimeFormatter HEADER_DATE_TIME = DateTimeFormatter.ofPattern("MM/dd/uuuu HH:mm", Locale.US);
    private static final DateTimeFormatter GENERATED_AT = DateTimeFormatter.ofPattern("MM/dd/uuuu HH:mm:ss z", Locale.US);

    private final IntakeReportingClient intakeReportingClient;
    private final AccountMaskingService accountMaskingService;

    public BaiReportLayoutService(IntakeReportingClient intakeReportingClient,
                                  AccountMaskingService accountMaskingService) {
        this.intakeReportingClient = intakeReportingClient;
        this.accountMaskingService = accountMaskingService;
    }

    public byte[] renderTransactionDetailPdf(String sourceFileId,
                                             List<Map<String, Object>> rows,
                                             UserContext user,
                                             String authorizationHeader) {
        BaiReportDocument report = load(sourceFileId, rows, authorizationHeader);
        if (report == null || report.accounts().isEmpty()) {
            return null;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new BaiPageEvent(pageDate(report)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font bankFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font lineFont = new Font(Font.HELVETICA, 14, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 13, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 13, Font.BOLD);

            addHeader(document, report, "BAI2 Account Activity Report", titleFont, bankFont, lineFont);
            addSection(document, "ACCOUNT POSITION", sectionFont, 24f);
            document.add(accountOverviewTable(report.accounts(), user, bodyFont));

            addSection(document, "ACTIVITY DETAIL", sectionFont, 28f);
            for (int accountIndex = 0; accountIndex < report.accounts().size(); accountIndex++) {
                BaiAccount account = report.accounts().get(accountIndex);
                addSection(document, "ACCOUNT " + safe(account.accountNumber()), bodyBold, accountIndex == 0 ? 10f : 20f);
                document.add(activityTable(account, user, bodyFont, bodyBold));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    public byte[] renderFileSummaryPdf(String sourceFileId,
                                       List<Map<String, Object>> rows,
                                       String authorizationHeader,
                                       String templateId) {
        BaiReportDocument report = load(sourceFileId, rows, authorizationHeader);
        if (report == null || report.accounts().isEmpty()) {
            return null;
        }

        BalanceFlavor flavor = BalanceFlavor.fromTemplateId(templateId);

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.LETTER, 36f, 36f, 56f, 40f);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new BaiPageEvent(pageDate(report)));
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD);
            Font bankFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font lineFont = new Font(Font.HELVETICA, 14, Font.NORMAL);
            Font sectionFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 13, Font.NORMAL);
            Font bodyBold = new Font(Font.HELVETICA, 13, Font.BOLD);

            addHeader(document, report, flavor.title(), titleFont, bankFont, lineFont);
            addSection(document, "FILE OVERVIEW", sectionFont, 24f);
            document.add(fileOverviewTable(report, bodyFont));

            addSection(document, flavor.sectionTitle(), sectionFont, 28f);
            for (int accountIndex = 0; accountIndex < report.accounts().size(); accountIndex++) {
                BaiAccount account = report.accounts().get(accountIndex);
                addSection(document, "ACCOUNT " + safe(account.accountNumber()), bodyBold, accountIndex == 0 ? 10f : 20f);
                document.add(balanceTable(account, flavor, bodyFont));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    private BaiReportDocument load(String sourceFileId,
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

    private BaiReportDocument parse(byte[] rawContent, List<Map<String, Object>> visibleRows) {
        List<String> lines = new String(rawContent, StandardCharsets.UTF_8)
                .lines()
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .toList();
        if (lines.isEmpty() || !lines.getFirst().startsWith("01,")) {
            return null;
        }

        Set<String> visibleAccounts = visibleSet(visibleRows, "accountNumber");

        BaiFileHeader fileHeader = null;
        BaiGroupHeader groupHeader = null;
        List<BaiAccount> accounts = new ArrayList<>();
        BaiAccount currentAccount = null;

        for (String line : lines) {
            String[] parts = split(line);
            if (parts.length == 0) {
                continue;
            }
            String code = parts[0];
            switch (code) {
                case "01" -> fileHeader = parseFileHeader(parts);
                case "02" -> groupHeader = parseGroupHeader(parts);
                case "03" -> {
                    BaiAccount account = parseAccountHeader(parts);
                    if (visibleAccounts.isEmpty() || visibleAccounts.contains(account.accountNumber())) {
                        accounts.add(account);
                        currentAccount = account;
                    } else {
                        currentAccount = null;
                    }
                }
                case "16" -> {
                    if (currentAccount != null) {
                        currentAccount.activities().add(parseActivity(parts));
                    }
                }
                default -> {
                }
            }
        }

        if (groupHeader == null || accounts.isEmpty()) {
            return null;
        }
        return new BaiReportDocument(fileHeader, groupHeader, accounts);
    }

    private String[] split(String line) {
        return line.replace("/", "").split(",", -1);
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

    private BaiFileHeader parseFileHeader(String[] parts) {
        return new BaiFileHeader(
                part(parts, 1),
                part(parts, 2),
                parseDateTime(part(parts, 3), part(parts, 4))
        );
    }

    private BaiGroupHeader parseGroupHeader(String[] parts) {
        return new BaiGroupHeader(
                part(parts, 1),
                part(parts, 2),
                parseDateTime(part(parts, 4), part(parts, 5)),
                part(parts, 6)
        );
    }

    private BaiAccount parseAccountHeader(String[] parts) {
        Map<String, BigDecimal> balances = new LinkedHashMap<>();
        String currency = part(parts, 2);
        for (int index = 3; index + 1 < parts.length; index += 2) {
            String code = part(parts, index);
            String amount = part(parts, index + 1);
            if (code.isBlank() || amount.isBlank()) {
                continue;
            }
            balances.put(code, parseAmount(amount));
        }
        return new BaiAccount(part(parts, 1), currency, balances, new ArrayList<>());
    }

    private BaiActivity parseActivity(String[] parts) {
        String code = part(parts, 1);
        BigDecimal amount = parseAmount(part(parts, 2));
        return new BaiActivity(
                code,
                transactionDescription(code),
                amount,
                amount.signum() < 0 ? "DEBIT" : "CREDIT",
                part(parts, 4)
        );
    }

    private PdfPTable accountOverviewTable(List<BaiAccount> accounts,
                                           UserContext user,
                                           Font bodyFont) throws DocumentException {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{1f, 1f, 1f});
        table.setSpacingBefore(10f);

        for (BaiAccount account : accounts) {
            table.addCell(blockCell(List.of(
                    "Account: " + safe(accountMaskingService.maskAccount(account.accountNumber(), user)),
                    "Currency: " + safe(account.currency()),
                    "Opening Ledger: $" + formatMoney(account.balance("010")),
                    "Closing Ledger: $" + formatMoney(account.balance("015")),
                    "Available Balance: $" + formatMoney(account.balance("040"))
            ), bodyFont));
        }
        return table;
    }

    private PdfPTable activityTable(BaiAccount account,
                                    UserContext user,
                                    Font bodyFont,
                                    Font bodyBold) throws DocumentException {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{0.9f, 1.5f, 0.9f, 1.2f});
        table.setSpacingBefore(8f);
        table.addCell(labelCell("Code", bodyBold));
        table.addCell(labelCell("Description", bodyBold));
        table.addCell(labelCell("Direction", bodyBold));
        table.addCell(labelCell("Amount / Reference", bodyBold));

        for (BaiActivity activity : account.activities()) {
            table.addCell(blockCell(List.of(activity.code()), bodyFont));
            table.addCell(blockCell(List.of(activity.description()), bodyFont));
            table.addCell(blockCell(List.of(activity.direction()), bodyFont));
            table.addCell(blockCell(List.of(
                    "$" + formatMoney(activity.amount()),
                    "Reference: " + safe(activity.reference())
            ), bodyFont));
        }

        if (account.activities().isEmpty()) {
            table.addCell(blockCell(List.of("No activity"), bodyFont));
            table.addCell(blockCell(List.of("No activity"), bodyFont));
            table.addCell(blockCell(List.of("No activity"), bodyFont));
            table.addCell(blockCell(List.of("No activity"), bodyFont));
        }
        return table;
    }

    private PdfPTable fileOverviewTable(BaiReportDocument report, Font bodyFont) throws DocumentException {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{1f, 1f, 1f});
        table.setSpacingBefore(10f);
        table.addCell(blockCell(List.of(
                "Bank: " + safe(report.groupHeader().receiverName()),
                "Origin ID: " + safe(report.groupHeader().originatorId()),
                "File Sender ID: " + safe(report.fileHeader() == null ? null : report.fileHeader().senderId())
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "As Of: " + formatDateTime(report.groupHeader().asOf()),
                "Currency: " + safe(report.groupHeader().currency()),
                "Account Count: " + report.accounts().size()
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "Opening Ledger Total: $" + formatMoney(sumBalance(report.accounts(), "010")),
                "Closing Ledger Total: $" + formatMoney(sumBalance(report.accounts(), "015")),
                "Available Balance Total: $" + formatMoney(sumBalance(report.accounts(), "040"))
        ), bodyFont));
        return table;
    }

    private PdfPTable balanceTable(BaiAccount account,
                                   BalanceFlavor flavor,
                                   Font bodyFont) throws DocumentException {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100f);
        table.setWidths(new float[]{1f, 1f, 1f});
        table.setSpacingBefore(8f);
        table.addCell(blockCell(List.of(
                "Account: " + safe(account.accountNumber()),
                "Currency: " + safe(account.currency()),
                flavor.label() + ": $" + formatMoney(account.balance(flavor.code()))
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "Opening Ledger: $" + formatMoney(account.balance("010")),
                "Closing Ledger: $" + formatMoney(account.balance("015")),
                "Available Balance: $" + formatMoney(account.balance("040"))
        ), bodyFont));
        table.addCell(blockCell(List.of(
                "Activity Count: " + account.activities().size(),
                "Credit Activity: $" + formatMoney(totalDirection(account, false)),
                "Debit Activity: $" + formatMoney(totalDirection(account, true))
        ), bodyFont));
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
        paragraph.setLeading(0f, 1.45f);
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
        cell.setPaddingRight(16f);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        return cell;
    }

    private void addHeader(Document document,
                           BaiReportDocument report,
                           String title,
                           Font titleFont,
                           Font bankFont,
                           Font lineFont) throws DocumentException {
        addCentered(document, title, titleFont, 18f);
        addLeft(document, safe(report.groupHeader().receiverName()), bankFont, 12f);
        addLeft(document, "Sender: " + safe(report.fileHeader() == null ? null : report.fileHeader().senderId()) + "    Origin: " + safe(report.groupHeader().originatorId()), lineFont, 6f);
        addLeft(document, "As Of Date and Time: " + formatDateTime(report.groupHeader().asOf()), lineFont, 6f);
        addLeft(document, "Currency: " + safe(report.groupHeader().currency()), lineFont, 16f);
        addLeft(document, "Generated: " + GENERATED_AT.format(Instant.now().atZone(REPORT_ZONE)), lineFont, 6f);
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

    private LocalDateTime parseDateTime(String rawDate, String rawTime) {
        String date = rawDate == null ? "" : rawDate.trim();
        if (date.length() != 6) {
            return null;
        }
        String time = rawTime == null ? "" : rawTime.trim();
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

    private BigDecimal parseAmount(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value).movePointLeft(2);
    }

    private String transactionDescription(String code) {
        return switch (code) {
            case "010" -> "Opening Ledger Balance";
            case "015" -> "Closing Ledger Balance";
            case "040" -> "Available Balance";
            case "195" -> "Incoming Transfer Credit";
            case "495" -> "Service Charge";
            default -> "BAI2 Activity " + code;
        };
    }

    private BigDecimal sumBalance(List<BaiAccount> accounts, String code) {
        return accounts.stream().map(account -> account.balance(code)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalDirection(BaiAccount account, boolean debit) {
        return account.activities().stream()
                .filter(activity -> debit ? activity.amount().signum() < 0 : activity.amount().signum() >= 0)
                .map(BaiActivity::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .abs();
    }

    private String formatMoney(BigDecimal amount) {
        return amount == null ? "0.00" : ReportPresentationService.moneyFormat().format(amount.abs());
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : HEADER_DATE_TIME.format(value);
    }

    private String pageDate(BaiReportDocument report) {
        LocalDate date = report.groupHeader().asOf() == null ? LocalDate.now(REPORT_ZONE) : report.groupHeader().asOf().toLocalDate();
        return PAGE_DATE.format(date);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String part(String[] parts, int index) {
        return index < parts.length ? parts[index].trim() : "";
    }

    private record BaiReportDocument(BaiFileHeader fileHeader, BaiGroupHeader groupHeader, List<BaiAccount> accounts) {
    }

    private record BaiFileHeader(String senderId, String receiverId, LocalDateTime createdAt) {
    }

    private record BaiGroupHeader(String receiverName, String originatorId, LocalDateTime asOf, String currency) {
    }

    private static final class BaiAccount {
        private final String accountNumber;
        private final String currency;
        private final Map<String, BigDecimal> balances;
        private final List<BaiActivity> activities;

        private BaiAccount(String accountNumber,
                           String currency,
                           Map<String, BigDecimal> balances,
                           List<BaiActivity> activities) {
            this.accountNumber = accountNumber;
            this.currency = currency;
            this.balances = balances;
            this.activities = activities;
        }

        private String accountNumber() {
            return accountNumber;
        }

        private String currency() {
            return currency;
        }

        private List<BaiActivity> activities() {
            return activities;
        }

        private BigDecimal balance(String code) {
            return balances.getOrDefault(code, BigDecimal.ZERO);
        }
    }

    private record BaiActivity(String code, String description, BigDecimal amount, String direction, String reference) {
    }

    private enum BalanceFlavor {
        FILE("BAI2 File Summary Report", "ACCOUNT BALANCE SUMMARY", "Closing Ledger", "015"),
        OPENING("BAI2 Opening Balance Report", "OPENING LEDGER BALANCE", "Opening Ledger", "010"),
        CLOSING("BAI2 Closing Balance Report", "CLOSING LEDGER BALANCE", "Closing Ledger", "015"),
        AVAILABLE("BAI2 Available Balance Report", "AVAILABLE BALANCE", "Available Balance", "040");

        private final String title;
        private final String sectionTitle;
        private final String label;
        private final String code;

        BalanceFlavor(String title, String sectionTitle, String label, String code) {
            this.title = title;
            this.sectionTitle = sectionTitle;
            this.label = label;
            this.code = code;
        }

        static BalanceFlavor fromTemplateId(String templateId) {
            return switch (templateId == null ? "" : templateId) {
                case "11" -> OPENING;
                case "12" -> CLOSING;
                case "13" -> AVAILABLE;
                default -> FILE;
            };
        }

        String title() {
            return title;
        }

        String sectionTitle() {
            return sectionTitle;
        }

        String label() {
            return label;
        }

        String code() {
            return code;
        }
    }

    private static final class BaiPageEvent extends PdfPageEventHelper {
        private final String leftHeader;
        private final Font font = new Font(Font.HELVETICA, 12, Font.NORMAL);

        private BaiPageEvent(String leftHeader) {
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
