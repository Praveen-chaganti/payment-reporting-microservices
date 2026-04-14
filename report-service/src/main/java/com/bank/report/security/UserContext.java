package com.bank.report.security;
import java.util.List;
public record UserContext(String username, List<String> roles, List<String> entitledAccounts) {}
