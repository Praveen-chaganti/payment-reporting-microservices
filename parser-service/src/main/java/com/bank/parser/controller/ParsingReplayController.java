package com.bank.parser.controller;

import com.bank.parser.dto.ParserExecutionResponse;
import com.bank.parser.service.ParsingWorkflowService;
import com.bank.shared.dto.FileReceivedEvent;
import com.bank.shared.model.FileType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/parser-replay")
public class ParsingReplayController {
    private final ParsingWorkflowService parsingWorkflowService;

    public ParsingReplayController(ParsingWorkflowService parsingWorkflowService) {
        this.parsingWorkflowService = parsingWorkflowService;
    }

    @PostMapping("/file/{id}")
    public ResponseEntity<?> replayFile(@PathVariable String id,
                                        @RequestParam FileType fileType,
                                        @RequestParam String objectKey,
                                        @RequestParam(required = false) String checksum,
                                        @RequestParam(defaultValue = "admin") String requestedBy,
                                        @RequestParam(defaultValue = "true") boolean dryRun) {
        FileReceivedEvent event = new FileReceivedEvent(Long.valueOf(id), objectKey, checksum, fileType, Instant.now());
        try {
            return ResponseEntity.ok(parsingWorkflowService.executeParsing(event, dryRun, requestedBy, false));
        } catch (RuntimeException ex) {
            Throwable root = rootCause(ex);
            HttpStatus status = root instanceof IllegalArgumentException ? HttpStatus.BAD_REQUEST : HttpStatus.INTERNAL_SERVER_ERROR;
            return ResponseEntity.status(status).body(Map.of(
                    "message", root.getMessage() == null ? "Replay failed" : root.getMessage(),
                    "fileId", id,
                    "fileType", fileType.name(),
                    "objectKey", objectKey
            ));
        }
    }

    private Throwable rootCause(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }
}
