package com.bank.parser.service;

import com.bank.parser.dto.ParserExecutionResponse;
import com.bank.parser.engine.spi.ParseResult;
import com.bank.parser.engine.spi.PaymentFileParser;
import com.bank.shared.dto.FileReceivedEvent;
import com.bank.shared.dto.ParserDlqEvent;
import com.bank.shared.dto.ParserReplayEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Instant;

@Service
public class ParsingWorkflowService {
    private static final Logger log = LoggerFactory.getLogger(ParsingWorkflowService.class);
    private final SourceFileStorageService sourceFileStorageService;
    private final ParsePersistenceService parsePersistenceService;
    private final PaymentParserResolver paymentParserResolver;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TransactionEnrichmentService transactionEnrichmentService;
    private final ObjectMapper objectMapper;

    @Value("${app.kafka.topics.parsed:payments.parsed}")
    private String parsedTopic;
    @Value("${app.kafka.topics.dlq:payments.parser.dlq}")
    private String dlqTopic;

    public ParsingWorkflowService(SourceFileStorageService sourceFileStorageService,
                                  ParsePersistenceService parsePersistenceService,
                                  PaymentParserResolver paymentParserResolver,
                                  KafkaTemplate<String, Object> kafkaTemplate,
                                  TransactionEnrichmentService transactionEnrichmentService,
                                  ObjectMapper objectMapper) {
        this.sourceFileStorageService = sourceFileStorageService;
        this.parsePersistenceService = parsePersistenceService;
        this.paymentParserResolver = paymentParserResolver;
        this.kafkaTemplate = kafkaTemplate;
        this.transactionEnrichmentService = transactionEnrichmentService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.topics.received:files.received}", groupId = "parser-service")
    public void consumeReceived(FileReceivedEvent event) {
        log.info("Parsing fileId={} storagePath={} declaredType={}",
                event.fileId(), event.objectKey(), event.declaredType());
        executeParsing(event, false, null, true);
    }

    @KafkaListener(topics = "${app.kafka.topics.replay:payments.replay}", groupId = "parser-replay-service")
    public void consumeReplay(ParserReplayEvent event) {
        FileReceivedEvent fileEvent = new FileReceivedEvent(
                event.fileId(),
                event.objectKey(),
                event.checksum(),
                event.declaredType(),
                event.requestedAt() == null ? Instant.now() : event.requestedAt());
        executeParsing(fileEvent, event.dryRun(), event.requestedBy(), true);
    }

    public ParserExecutionResponse executeParsing(FileReceivedEvent event, boolean dryRun, String requestedBy) {
        return executeParsing(event, dryRun, requestedBy, true);
    }

    public ParserExecutionResponse executeParsing(FileReceivedEvent event, boolean dryRun, String requestedBy, boolean publishEvents) {
        String actor = requestedBy == null ? "system" : requestedBy;
        try (InputStream inputStream = sourceFileStorageService.readObject(event.objectKey())) {
            PaymentFileParser parser = paymentParserResolver.resolveParser(event);
            ParseResult result = parser.parse(event, inputStream);
            log.info("Parsed fileId={} with parser={} transactions={} errors={}",
                    event.fileId(), parser.getClass().getSimpleName(), result.getTransactions().size(), result.getErrors().size());
            transactionEnrichmentService.enrich(result.getTransactions());
            parsePersistenceService.persistResult(String.valueOf(event.fileId()), result, dryRun);
            parsePersistenceService.recordReplay(String.valueOf(event.fileId()), actor, parser.parserVersion(), dryRun, "SUCCESS",
                    "Parsed " + result.getTransactions().size() + " transactions");
            if (publishEvents) {
                publishParsedAck(event, result, parser);
            }
            return new ParserExecutionResponse(
                    event.fileId(),
                    parser.getClass().getSimpleName(),
                    parser.parserVersion(),
                    result.getSourceFormat(),
                    result.getTransactions().size(),
                    result.getErrors().size(),
                    dryRun,
                    actor,
                    "SUCCESS"
            );
        } catch (Exception ex) {
            log.error("Failed to parse fileId={} declaredType={} objectKey={}", event.fileId(), event.declaredType(), event.objectKey(), ex);
            parsePersistenceService.recordReplay(String.valueOf(event.fileId()), actor, "unknown", dryRun, "FAILED", ex.getMessage());
            if (publishEvents) {
                publishDlqEvent(event, ex);
            }
            throw new RuntimeException(ex);
        }
    }

    private void publishParsedAck(FileReceivedEvent event, ParseResult result, PaymentFileParser parser) throws Exception {
        ParsedAck ack = new ParsedAck(event.fileId(), result.getTransactions().size(), result.getErrors().size(), parser.parserVersion());
        kafkaTemplate.send(parsedTopic, objectMapper.writeValueAsString(ack));
    }

    private void publishDlqEvent(FileReceivedEvent event, Exception ex) {
        kafkaTemplate.send(dlqTopic, new ParserDlqEvent(
                event.fileId(),
                event.objectKey(),
                event.checksum(),
                event.declaredType(),
                "unknown",
                "PARSE_FAILED",
                ex.getMessage(),
                Instant.now()));
    }

    public record ParsedAck(Long fileId, int transactionCount, int errorCount, String parserVersion) {}
}
