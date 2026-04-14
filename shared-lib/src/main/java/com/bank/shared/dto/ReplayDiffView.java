package com.bank.shared.dto;
import java.util.List;
public record ReplayDiffView(String sourceFileId, String oldParserVersion, String newParserVersion, List<String> additions, List<String> removals, List<String> changes) {}
