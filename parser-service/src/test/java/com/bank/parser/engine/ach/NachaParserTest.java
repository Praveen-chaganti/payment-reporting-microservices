package com.bank.parser.engine.ach;

import com.bank.parser.engine.spi.ParseResult;
import com.bank.shared.dto.FileReceivedEvent;
import com.bank.shared.model.FileType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NachaParserTest {

    @Test
    void parsesEntryAndAddendaAndValidatesControlTotals() throws Exception {
        NachaParser parser = new NachaParser();
        FileReceivedEvent event = new FileReceivedEvent(42L, "sample.ach", null, FileType.NACHA, Instant.parse("2026-03-19T00:00:00Z"));

        String content = String.join("\n",
                fileHeader(),
                batchHeader(),
                entryDetail(),
                addenda(),
                batchControl(),
                fileControl());

        ParseResult result = parser.parse(event, new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));

        assertEquals(1, result.getTransactions().size());
        assertEquals(0, result.getErrors().size());

        var transaction = result.getTransactions().getFirst();
        assertEquals("0000001", transaction.getBatchId());
        assertEquals("123456789012", transaction.getAccountNumber());
        assertEquals("125.00", transaction.getAmount().toPlainString());
        assertEquals("CREDIT", transaction.getDebitCreditFlag());
        assertEquals("EMPLOYEE NAME", transaction.getReceiverName());
        assertEquals("PPD PAYROLL | PAYROLL DETAILS", transaction.getTransactionDescription());
        assertTrue(transaction.getReferenceNumber().contains("EMP001"));
        assertTrue(transaction.getReferenceNumber().contains("ADDENDA"));
    }

    @Test
    void failsWhenAnyRecordHasInvalidLength() {
        NachaParser parser = new NachaParser();
        FileReceivedEvent event = new FileReceivedEvent(42L, "bad-sample.ach", null, FileType.NACHA, Instant.parse("2026-03-19T00:00:00Z"));

        String content = String.join("\n",
                fileHeader(),
                batchHeader(),
                entryDetail().substring(0, 93),
                addenda(),
                batchControl(),
                fileControl());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> parser.parse(event, new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8))));

        assertTrue(error.getMessage().contains("ENTRY_DETAIL"));
        assertTrue(error.getMessage().contains("expected 94"));
    }

    private static String fileHeader() {
        return pad("101 123456789 9876543212603171200A094101BANKA          BANKB");
    }

    private static String batchHeader() {
        return fixed(
                "5",
                field("225", 3),
                field("COMPANY NAME", 16),
                field("", 20),
                field("1234567890", 10),
                field("PPD", 3),
                field("PAYROLL", 10),
                field("", 6),
                field("260317", 6),
                field("", 3),
                field("1", 1),
                field("12345678", 8),
                field("0000001", 7)
        );
    }

    private static String entryDetail() {
        return fixed(
                "6",
                field("22", 2),
                field("12345678", 8),
                field("0", 1),
                field("123456789012", 17),
                field("0000012500", 10),
                field("EMP001", 15),
                field("EMPLOYEE NAME", 22),
                field("", 2),
                field("1", 1),
                field("123456780000001", 15)
        );
    }

    private static String addenda() {
        return fixed(
                "7",
                field("05", 2),
                field("PAYROLL DETAILS", 80),
                field("0001", 4),
                field("0000001", 7)
        );
    }

    private static String batchControl() {
        return fixed(
                "8",
                field("225", 3),
                field("000002", 6),
                field("0012345678", 10),
                field("000000000000", 12),
                field("000000001250", 12),
                field("1234567890", 10),
                field("", 19),
                field("", 6),
                field("12345678", 8),
                field("0000001", 7)
        );
    }

    private static String fileControl() {
        return fixed(
                "9",
                field("000001", 6),
                field("000001", 6),
                field("00000002", 8),
                field("0012345678", 10),
                field("000000000000", 12),
                field("000000001250", 12),
                field("", 39)
        );
    }

    private static String pad(String value) {
        return String.format("%-94s", value);
    }

    private static String fixed(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            builder.append(part);
        }
        return pad(builder.toString().substring(0, Math.min(builder.length(), 94)));
    }

    private static String field(String value, int length) {
        return String.format("%-" + length + "s", value == null ? "" : value).substring(0, length);
    }
}
