package com.bank.parser.service;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ParserVersionCatalog {
    private final Map<String, String> versions = new ConcurrentHashMap<>();

    public void register(String parser, String version) { versions.put(parser, version); }
    public Map<String, String> snapshot() { return Map.copyOf(versions); }
}
