package com.bank.parser.engine.spi;

import com.bank.shared.dto.FileReceivedEvent;
import java.io.InputStream;

public interface PaymentFileParser {
    boolean supports(FileReceivedEvent event);
    ParseResult parse(FileReceivedEvent event, InputStream inputStream) throws Exception;
    String parserVersion();
}
