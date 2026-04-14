package com.bank.report.dto;

public record TemplateAccountDto(
        Long id,
        String accountNumber,
        String accountName,
        Boolean activeFlag
) {
}
