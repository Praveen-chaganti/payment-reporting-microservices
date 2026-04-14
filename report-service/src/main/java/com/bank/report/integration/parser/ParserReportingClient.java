package com.bank.report.integration.parser;

import com.bank.shared.dto.ParsedTransactionDto;
import com.bank.shared.dto.SourceFileErrorDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Optional;

@Service
public class ParserReportingClient {
    private final RestTemplate restTemplate = new RestTemplate();
    private static final int DEFAULT_RETRY_ATTEMPTS = 4;
    private static final long DEFAULT_RETRY_DELAY_MS = 1500L;

    @Value("${app.parser-service.base-url}")
    private String baseUrl;
    @Value("${app.parser-service.retry-attempts:4}")
    private int retryAttempts;
    @Value("${app.parser-service.retry-delay-ms:1500}")
    private long retryDelayMs;

    public List<ParsedTransactionDto> fetchTransactions(String sourceFileId, String authorizationHeader) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/api/transactions")
                .queryParamIfPresent("sourceFileId", Optional.ofNullable(sourceFileId))
                .toUriString();
        return withRetry(() -> restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity(authorizationHeader),
                new ParameterizedTypeReference<List<ParsedTransactionDto>>() { }
        ).getBody());
    }

    public List<SourceFileErrorDto> fetchSourceFileErrors(String sourceFileId, String authorizationHeader) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/api/source-file-errors")
                .queryParamIfPresent("sourceFileId", Optional.ofNullable(sourceFileId))
                .toUriString();
        return withRetry(() -> restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity(authorizationHeader),
                new ParameterizedTypeReference<List<SourceFileErrorDto>>() { }
        ).getBody());
    }

    private HttpEntity<?> entity(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            return HttpEntity.EMPTY;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
        return new HttpEntity<>(headers);
    }

    private <T> T withRetry(ParserCall<T> parserCall) {
        int maxAttempts = retryAttempts > 0 ? retryAttempts : DEFAULT_RETRY_ATTEMPTS;
        long delay = retryDelayMs > 0 ? retryDelayMs : DEFAULT_RETRY_DELAY_MS;
        ResourceAccessException lastException = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return parserCall.call();
            } catch (ResourceAccessException ex) {
                lastException = ex;
                if (attempt == maxAttempts) {
                    break;
                }
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    throw ex;
                }
            }
        }

        throw lastException == null ? new ResourceAccessException("Parser service request failed") : lastException;
    }

    @FunctionalInterface
    private interface ParserCall<T> {
        T call();
    }
}
