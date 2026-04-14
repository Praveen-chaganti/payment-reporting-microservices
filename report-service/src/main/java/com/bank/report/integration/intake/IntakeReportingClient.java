package com.bank.report.integration.intake;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class IntakeReportingClient {
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.intake-service.base-url}")
    private String baseUrl;

    public byte[] fetchSourceFileContent(String sourceFileId, String authorizationHeader) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/api/files/{id}/content")
                .queryParam("disposition", "inline")
                .buildAndExpand(sourceFileId)
                .toUriString();
        return restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity(authorizationHeader),
                byte[].class
        ).getBody();
    }

    private HttpEntity<?> entity(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            return HttpEntity.EMPTY;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
        return new HttpEntity<>(headers);
    }
}
