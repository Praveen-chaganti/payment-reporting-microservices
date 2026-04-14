package com.bank.report.service;

import com.bank.report.security.UserContext;
import org.springframework.stereotype.Service;

@Service
public class AccountMaskingService {
    public String maskAccount(String accountNumber, UserContext user) {
        if (accountNumber == null) {
            return null;
        }
        if (user == null) {
            return masked(accountNumber);
        }
        if (user.roles().contains("ADMIN") || user.roles().contains("TREASURY_USER")) {
            return accountNumber;
        }
        return masked(accountNumber);
    }

    private String masked(String value) {
        return value.length() <= 4 ? "****" : "****" + value.substring(value.length() - 4);
    }
}
