package com.bank.parser.controller;

import com.bank.parser.service.ParsedDataQueryService;
import com.bank.shared.dto.ParsedTransactionDto;
import com.bank.shared.dto.SourceFileErrorDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ParsedDataController {
    private final ParsedDataQueryService parsedDataQueryService;

    public ParsedDataController(ParsedDataQueryService parsedDataQueryService) {
        this.parsedDataQueryService = parsedDataQueryService;
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<ParsedTransactionDto>> listTransactions(@RequestParam(required = false) String sourceFileId) {
        return ResponseEntity.ok(parsedDataQueryService.listTransactions(sourceFileId));
    }

    @GetMapping("/source-file-errors")
    public ResponseEntity<List<SourceFileErrorDto>> listSourceFileErrors(@RequestParam(required = false) String sourceFileId) {
        return ResponseEntity.ok(parsedDataQueryService.listSourceFileErrors(sourceFileId));
    }
}
