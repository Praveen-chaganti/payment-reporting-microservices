package com.bank.parser.dto;

import java.time.Instant;

public record FileLoadEventResponse(
        Long id,
        String status,
        String message,
        String parserVersion,
        Instant createdAt
) {
}
