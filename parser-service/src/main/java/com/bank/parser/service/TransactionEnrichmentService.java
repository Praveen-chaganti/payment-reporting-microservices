package com.bank.parser.service;

import com.bank.parser.model.CanonicalTransaction;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TransactionEnrichmentService {
    private final JsonRuleEnrichmentService jsonRuleEnrichmentService;
    private final DroolsEnrichmentService droolsEnrichmentService;

    public TransactionEnrichmentService(JsonRuleEnrichmentService jsonRuleEnrichmentService,
                                        DroolsEnrichmentService droolsEnrichmentService) {
        this.jsonRuleEnrichmentService = jsonRuleEnrichmentService;
        this.droolsEnrichmentService = droolsEnrichmentService;
    }

    public void enrich(List<CanonicalTransaction> transactions) {
        jsonRuleEnrichmentService.enrich(transactions);
        droolsEnrichmentService.enrich(transactions);
    }
}
