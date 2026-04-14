package com.bank.shared.dto;
import java.util.List;
public record IsoValidationResult(boolean xsdValid, boolean businessValid, List<String> errors, List<String> warnings) {}
