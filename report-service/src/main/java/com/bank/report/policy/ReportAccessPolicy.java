package com.bank.report.policy;

import com.bank.report.security.UserContext;
import org.springframework.stereotype.Service;

@Service
public class ReportAccessPolicy {
    public boolean canAccessAccount(UserContext user, String account) {
        if (user == null) {
            return false;
        }
        if (user.roles().contains("ADMIN")) {
            return true;
        }
        return user.entitledAccounts().contains("*") || user.entitledAccounts().contains(account);
    }
}
