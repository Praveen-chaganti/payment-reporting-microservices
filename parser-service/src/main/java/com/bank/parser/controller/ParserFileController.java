package com.bank.parser.controller;

import com.bank.parser.dto.FileLoadEventResponse;
import com.bank.parser.dto.FileLoadSummaryResponse;
import com.bank.parser.service.FileLoadQueryService;
import com.bank.shared.dto.SourceFileErrorDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/parser/files")
public class ParserFileController {
    private final FileLoadQueryService fileLoadQueryService;

    public ParserFileController(FileLoadQueryService fileLoadQueryService) {
        this.fileLoadQueryService = fileLoadQueryService;
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<FileLoadSummaryResponse> getSummary(@PathVariable String id) {
        return ResponseEntity.ok(fileLoadQueryService.getSummary(id));
    }

    @GetMapping("/{id}/events")
    public ResponseEntity<List<FileLoadEventResponse>> getEvents(@PathVariable String id) {
        return ResponseEntity.ok(fileLoadQueryService.listEvents(id));
    }

    @GetMapping("/{id}/errors")
    public ResponseEntity<List<SourceFileErrorDto>> getErrors(@PathVariable String id) {
        return ResponseEntity.ok(fileLoadQueryService.listErrors(id));
    }

    @DeleteMapping("/{id}/data")
    public ResponseEntity<Map<String, Object>> purgeData(@PathVariable String id) {
        return ResponseEntity.ok(fileLoadQueryService.purgeFileData(id));
    }
}
