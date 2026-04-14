package com.bank.parser.engine.wire;

import com.bank.parser.model.CanonicalTransaction;
import com.bank.parser.engine.spi.AbstractParserSupport;
import com.bank.parser.engine.spi.ParseResult;
import com.bank.parser.engine.spi.PaymentFileParser;
import com.bank.parser.engine.spi.RtpPaymentDetailDraft;
import com.bank.parser.engine.spi.WirePaymentDetailDraft;
import com.bank.shared.dto.FileReceivedEvent;
import com.bank.shared.model.FileType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class JsonWireRtpParser extends AbstractParserSupport implements PaymentFileParser {
    private final ObjectMapper objectMapper;
    public JsonWireRtpParser(ObjectMapper objectMapper) { this.objectMapper = objectMapper; }

    @Override
    public boolean supports(FileReceivedEvent event) {
        return event.declaredType() == FileType.WIRE || event.declaredType() == FileType.RTP;
    }

    @Override
    public ParseResult parse(FileReceivedEvent event, InputStream inputStream) throws Exception {
        ParseResult result = new ParseResult();
        result.setParserVersion(parserVersion());
        result.setSourceFormat(event.declaredType().name());
        if (event.declaredType() == FileType.WIRE) {
            Map<String,Object> map = objectMapper.readValue(inputStream, new TypeReference<>(){});
            addParsedMessage(result, event, map);
        } else {
            List<Map<String,Object>> list = objectMapper.readValue(inputStream, new TypeReference<>(){});
            for (Map<String,Object> map : list) addParsedMessage(result, event, map);
        }
        return result;
    }

    private void addParsedMessage(ParseResult result, FileReceivedEvent event, Map<String,Object> map) throws Exception {
        CanonicalTransaction tx = fromMap(event, map);
        result.addTransaction(tx);
        if (event.declaredType() == FileType.WIRE) {
            result.addWirePaymentDetail(toWireDetail(tx, map));
        } else if (event.declaredType() == FileType.RTP) {
            result.addRtpPaymentDetail(toRtpDetail(tx, map));
        }
    }

    private CanonicalTransaction fromMap(FileReceivedEvent event, Map<String,Object> map) throws Exception {
        CanonicalTransaction tx = baseTx(event);
        tx.setRailType(event.declaredType().name());
        tx.setAccountNumber(String.valueOf(map.getOrDefault("accountNumber", map.getOrDefault("debtorAccount", "UNKNOWN"))));
        tx.setReceiverName(String.valueOf(map.getOrDefault("receiverName", map.getOrDefault("creditorName", "UNKNOWN"))));
        tx.setSenderName(String.valueOf(map.getOrDefault("senderName", map.getOrDefault("debtorName", "UNKNOWN"))));
        tx.setReferenceNumber(String.valueOf(map.getOrDefault("reference", map.getOrDefault("messageId", ""))));
        tx.setTraceNumber(tx.getReferenceNumber());
        tx.setAmount(new java.math.BigDecimal(String.valueOf(map.getOrDefault("amount", "0"))));
        tx.setCurrency(String.valueOf(map.getOrDefault("currency", "USD")));
        tx.setDebitCreditFlag("CREDIT");
        tx.setRawPayloadJson(objectMapper.writeValueAsString(map));
        return tx;
    }

    private WirePaymentDetailDraft toWireDetail(CanonicalTransaction tx, Map<String, Object> map) throws Exception {
        WirePaymentDetailDraft detail = new WirePaymentDetailDraft();
        detail.setTransaction(tx);
        detail.setWireType(asString(map.getOrDefault("wireType", map.get("type"))));
        detail.setMessageId(asString(map.getOrDefault("messageId", map.get("reference"))));
        detail.setImad(asString(map.get("imad")));
        detail.setOmad(asString(map.get("omad")));
        detail.setSenderBankId(asString(map.getOrDefault("senderBankId", map.get("originatorBankId"))));
        detail.setReceiverBankId(asString(map.getOrDefault("receiverBankId", map.get("beneficiaryBankId"))));
        detail.setOriginatorName(asString(map.getOrDefault("senderName", map.get("originatorName"))));
        detail.setOriginatorAccount(asString(map.getOrDefault("originatorAccount", map.get("accountNumber"))));
        detail.setBeneficiaryName(asString(map.getOrDefault("receiverName", map.get("beneficiaryName"))));
        detail.setBeneficiaryAccount(asString(map.get("beneficiaryAccount")));
        detail.setBusinessFunctionCode(asString(map.get("businessFunctionCode")));
        detail.setMessageStatus(asString(map.getOrDefault("status", "PARSED")));
        detail.setRawMessageJson(objectMapper.writeValueAsString(map));
        return detail;
    }

    private RtpPaymentDetailDraft toRtpDetail(CanonicalTransaction tx, Map<String, Object> map) throws Exception {
        RtpPaymentDetailDraft detail = new RtpPaymentDetailDraft();
        detail.setTransaction(tx);
        detail.setMessageId(asString(map.get("messageId")));
        detail.setEndToEndId(asString(map.getOrDefault("endToEndId", map.get("reference"))));
        detail.setRequestForPaymentId(asString(map.get("requestForPaymentId")));
        detail.setDebtorName(asString(map.getOrDefault("debtorName", map.get("senderName"))));
        detail.setDebtorAccount(asString(map.getOrDefault("debtorAccount", map.get("accountNumber"))));
        detail.setCreditorName(asString(map.getOrDefault("creditorName", map.get("receiverName"))));
        detail.setCreditorAccount(asString(map.get("creditorAccount")));
        detail.setRemittanceInformation(extractRemittance(map));
        detail.setClearingSystemReference(asString(map.get("clearingSystemReference")));
        detail.setSettlementMethod(asString(map.get("settlementMethod")));
        detail.setMessageStatus(asString(map.getOrDefault("status", "PARSED")));
        detail.setRawMessageJson(objectMapper.writeValueAsString(map));
        return detail;
    }

    private String extractRemittance(Map<String, Object> map) {
        Object remittance = map.get("remittanceInformation");
        if (remittance == null) {
            remittance = map.get("remittance");
        }
        if (remittance instanceof Map<?, ?> nestedMap) {
            return nestedMap.values().stream().map(String::valueOf).reduce((left, right) -> left + " " + right).orElse("");
        }
        if (remittance instanceof List<?> list) {
            return list.stream().map(String::valueOf).reduce((left, right) -> left + " " + right).orElse("");
        }
        return asString(remittance);
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    @Override
    public String parserVersion() { return "json-wire-rtp-v1.0.0"; }
}
