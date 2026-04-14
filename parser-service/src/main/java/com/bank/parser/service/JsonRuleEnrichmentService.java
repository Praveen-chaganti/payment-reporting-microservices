package com.bank.parser.service;

import com.bank.parser.model.CanonicalTransaction;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class JsonRuleEnrichmentService {
    public void enrich(List<CanonicalTransaction> transactions) {
        for (CanonicalTransaction tx : transactions) {
            if (tx.getAccountNumber() != null && tx.getAccountNumber().length() > 4) {
                tx.setTransactionDescription((tx.getTransactionDescription() == null ? "" : tx.getTransactionDescription() + " | ") + "MASKABLE");
            }
        }
    }
}
