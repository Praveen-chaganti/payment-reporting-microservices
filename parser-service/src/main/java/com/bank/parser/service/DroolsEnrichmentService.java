package com.bank.parser.service;

import com.bank.parser.model.CanonicalTransaction;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DroolsEnrichmentService {
    public void enrich(List<CanonicalTransaction> transactions) {
        for (CanonicalTransaction tx : transactions) {
            if (tx.getAmount() != null && tx.getAmount().signum() < 0) {
                tx.setExceptionFlag(true);
                tx.setStatus("REQUIRES_REVIEW");
            }
        }
    }
}
