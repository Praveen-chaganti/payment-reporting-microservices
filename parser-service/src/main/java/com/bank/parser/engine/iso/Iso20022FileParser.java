package com.bank.parser.engine.iso;

import com.bank.parser.model.CanonicalTransaction;
import com.bank.parser.engine.spi.AbstractParserSupport;
import com.bank.parser.engine.spi.ParseError;
import com.bank.parser.engine.spi.ParseResult;
import com.bank.parser.engine.spi.PaymentFileParser;
import com.bank.shared.dto.FileReceivedEvent;
import com.bank.shared.model.FileType;
import org.springframework.stereotype.Component;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;

@Component
public class Iso20022FileParser extends AbstractParserSupport implements PaymentFileParser {
    @Override
    public boolean supports(FileReceivedEvent event) {
        return event.declaredType() == FileType.ISO20022;
    }

    @Override
    public ParseResult parse(FileReceivedEvent event, InputStream inputStream) throws Exception {
        ParseResult result = new ParseResult();
        result.setParserVersion(parserVersion());
        result.setSourceFormat("ISO20022");
        XMLInputFactory factory = XMLInputFactory.newFactory();
        XMLStreamReader reader = factory.createXMLStreamReader(inputStream);
        CanonicalTransaction current = null;
        String currentElement = null;
        int line = 0;
        while (reader.hasNext()) {
            int next = reader.next();
            line++;
            if (next == XMLStreamConstants.START_ELEMENT) {
                currentElement = reader.getLocalName();
                if ("Ntry".equals(currentElement) || "CdtTrfTxInf".equals(currentElement) || "TxInfAndSts".equals(currentElement)) {
                    current = baseTx(event);
                    current.setRailType("ISO20022");
                    current.setCurrency("USD");
                }
            } else if (next == XMLStreamConstants.CHARACTERS && current != null && currentElement != null && !reader.isWhiteSpace()) {
                String text = reader.getText().trim();
                switch (currentElement) {
                    case "AcctSvcrRef", "InstrId", "EndToEndId" -> current.setReferenceNumber(text);
                    case "Amt", "IntrBkSttlmAmt" -> { try { current.setAmount(new java.math.BigDecimal(text)); } catch (Exception ignored) {} }
                    case "Ccy" -> current.setCurrency(text);
                    case "Nm" -> { if (current.getSenderName() == null) current.setSenderName(text); else current.setReceiverName(text); }
                }
            } else if (next == XMLStreamConstants.END_ELEMENT) {
                String end = reader.getLocalName();
                if (current != null && ("Ntry".equals(end) || "CdtTrfTxInf".equals(end) || "TxInfAndSts".equals(end))) {
                    current.setDebitCreditFlag(current.getAmount() != null && current.getAmount().signum() < 0 ? "DEBIT" : "CREDIT");
                    current.setRawPayloadJson(rawNodeJson(end));
                    result.addTransaction(current);
                    current = null;
                }
            }
        }
        if (result.getTransactions().isEmpty()) {
            result.addError(new ParseError(line, "ISO", "ISO_NO_TX", "No ISO 20022 transaction nodes were detected", "WARN", null));
        }
        return result;
    }

    @Override
    public String parserVersion() { return "iso20022-stream-v1.0.0"; }
}
