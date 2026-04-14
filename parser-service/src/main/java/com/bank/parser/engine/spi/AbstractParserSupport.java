package com.bank.parser.engine.spi;

import com.bank.parser.model.CanonicalTransaction;
import com.bank.shared.dto.FileReceivedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.math.BigDecimal;
import java.time.Instant;

public abstract class AbstractParserSupport {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    protected CanonicalTransaction baseTx(FileReceivedEvent event) {
        CanonicalTransaction tx = new CanonicalTransaction();
        tx.setSourceFileId(String.valueOf(event.fileId()));
        tx.setTenantId("default");
        tx.setSourceFormat(event.declaredType().name());
        tx.setParserVersion(parserVersion());
        tx.setCurrency("USD");
        tx.setStatus("PARSED");
        tx.setPostingDate(Instant.now());
        tx.setValueDate(Instant.now());
        tx.setEffectiveDate(Instant.now());
        return tx;
    }
    protected String safeSlice(String s, int start, int end) {
        if (s == null || start >= s.length()) return "";
        return s.substring(start, Math.min(end, s.length()));
    }
    protected String rawRecordJson(String line) {
        try {
            return OBJECT_MAPPER.writeValueAsString(Map.of("record", line == null ? "" : line));
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize raw record", e);
        }
    }
    protected String rawNodeJson(String nodeName) {
        try {
            return OBJECT_MAPPER.writeValueAsString(Map.of("isoNode", nodeName == null ? "" : nodeName));
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize raw node", e);
        }
    }
    protected BigDecimal cents(String raw) {
        String normalized = raw == null ? "0" : raw.trim().replaceAll("[^0-9-]", "");
        if (normalized.isBlank() || normalized.equals("-")) return BigDecimal.ZERO;
        return new BigDecimal(normalized).movePointLeft(2);
    }
    protected abstract String parserVersion();
}
