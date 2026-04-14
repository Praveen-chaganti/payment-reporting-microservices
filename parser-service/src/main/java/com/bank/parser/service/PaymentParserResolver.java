package com.bank.parser.service;

import com.bank.parser.engine.spi.PaymentFileParser;
import com.bank.shared.dto.FileReceivedEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PaymentParserResolver {
    private final List<PaymentFileParser> parsers;

    public PaymentParserResolver(List<PaymentFileParser> parsers, ParserVersionCatalog parserVersionCatalog) {
        this.parsers = List.copyOf(parsers);
        this.parsers.forEach(parser ->
                parserVersionCatalog.register(parser.getClass().getSimpleName(), parser.parserVersion()));
    }

    public PaymentFileParser resolveParser(FileReceivedEvent event) {
        return parsers.stream()
                .filter(parser -> parser.supports(event))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No parser for " + event.declaredType()));
    }
}
