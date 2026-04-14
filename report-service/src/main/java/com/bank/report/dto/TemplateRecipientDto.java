package com.bank.report.dto;

public record TemplateRecipientDto(
        Long id,
        String email,
        Boolean activeFlag
) {
}
