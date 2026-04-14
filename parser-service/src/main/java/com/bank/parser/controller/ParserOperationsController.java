package com.bank.parser.controller;

import com.bank.parser.dto.ParserVersionResponse;
import com.bank.parser.service.ParserVersionCatalog;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parser-admin")
public class ParserOperationsController {
    private final ParserVersionCatalog parserVersionCatalog;

    public ParserOperationsController(ParserVersionCatalog parserVersionCatalog) {
        this.parserVersionCatalog = parserVersionCatalog;
    }

    @GetMapping("/versions")
    public ResponseEntity<List<ParserVersionResponse>> listParserVersions() {
        return ResponseEntity.ok(parserVersionCatalog.snapshot().entrySet().stream()
                .map(entry -> new ParserVersionResponse(entry.getKey(), entry.getValue()))
                .sorted(java.util.Comparator.comparing(ParserVersionResponse::parserName))
                .toList());
    }
}
