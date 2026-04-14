package com.bank.parser.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import java.io.InputStream;

@Service
public class ConfigDrivenLayoutService {
    private final ObjectMapper objectMapper;
    public ConfigDrivenLayoutService(ObjectMapper objectMapper) { this.objectMapper = objectMapper; }
    public JsonNode readLayout(String name) {
        try (InputStream is = new ClassPathResource("parser-layouts/" + name + ".json").getInputStream()) {
            return objectMapper.readTree(is);
        } catch (Exception ex) {
            return objectMapper.createObjectNode();
        }
    }
}
