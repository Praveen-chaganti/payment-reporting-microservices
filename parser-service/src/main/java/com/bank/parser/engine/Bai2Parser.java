package com.bank.parser.engine;

import com.bank.parser.model.CanonicalTransaction;
import com.bank.parser.engine.spi.AbstractParserSupport;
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
import java.util.ArrayList;
import java.util.List;

@Component
public class Bai2Parser extends AbstractParserSupport implements PaymentFileParser {
    @Override
    public boolean supports(FileReceivedEvent event) {
        return event.declaredType() == FileType.BAI2;
    }

    @Override
    public ParseResult parse(FileReceivedEvent event, InputStream inputStream) throws Exception {
        ParseResult result = new ParseResult();
        result.setParserVersion(parserVersion());
        result.setSourceFormat("BAI2");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line; int lineNo = 0; String currentAccount = null; List<CanonicalTransaction> accountTransactions = new ArrayList<>();
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                String[] parts = line.split(",");
                String code = parts[0].trim();
                switch (code) {
                    case "01", "02", "98", "99" -> { }
                    case "03" -> {
                        currentAccount = parts.length > 1 ? parts[1].trim() : null;
                        accountTransactions.clear();
                    }
                    case "16" -> {
                        CanonicalTransaction tx = baseTx(event);
                        tx.setRailType("BAI2");
                        tx.setSourceFormat("BAI2");
                        tx.setAccountNumber(currentAccount);
                        tx.setTransactionCode(parts.length > 1 ? parts[1].trim() : "UNKNOWN");
                        tx.setAmount(parts.length > 2 ? cents(parts[2]) : cents("0"));
                        tx.setDebitCreditFlag(tx.getAmount().signum() < 0 ? "DEBIT" : "CREDIT");
                        tx.setReferenceNumber(parts.length > 4 ? parts[4].trim() : null);
                        tx.setRawPayloadJson(rawRecordJson(line));
                        result.addTransaction(tx);
                        accountTransactions.add(tx);
                    }
                    case "49" -> {
                        if (parts.length > 1) {
                            try {
                                var expected = cents(parts[1]);
                                var actual = accountTransactions.stream().map(CanonicalTransaction::getAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
                                if (expected.compareTo(actual) != 0) {
                                    result.addError(new ParseError(lineNo, "ACCOUNT_TRAILER", "BAI2_TOTAL_MISMATCH", "Expected total=" + expected + " actual=" + actual, "ERROR", line));
                                }
                            } catch (Exception ex) {
                                result.addError(new ParseError(lineNo, "ACCOUNT_TRAILER", "BAI2_TOTAL_INVALID", ex.getMessage(), "ERROR", line));
                            }
                        }
                    }
                    default -> result.addError(new ParseError(lineNo, "UNKNOWN", "BAI2_UNKNOWN_RECORD", "Unsupported BAI2 record " + code, "WARN", line));
                }
            }
        }
        return result;
    }

    @Override
    public String parserVersion() { return "bai2-v2.0.0"; }
}
