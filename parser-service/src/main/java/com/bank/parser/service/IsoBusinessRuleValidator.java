package com.bank.parser.service;

import com.bank.parser.model.CanonicalTransaction;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class IsoBusinessRuleValidator {
    public List<String> validate(List<CanonicalTransaction> transactions) {
        List<String> violations = new ArrayList<>();
        for (CanonicalTransaction tx : transactions) {
            if (tx.getAmount() == null) violations.add("Amount missing for reference " + tx.getReferenceNumber());
            if (tx.getCurrency() == null || tx.getCurrency().isBlank()) violations.add("Currency missing for reference " + tx.getReferenceNumber());
        }
        return violations;
    }
}
