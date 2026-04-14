package com.bank.parser.service;

import com.bank.parser.model.PaymentTransaction;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class IsoReplayDiffService {
    public String summarize(List<PaymentTransaction> previous, int currentCount) {
        return "previousCount=" + previous.size() + ", currentCount=" + currentCount;
    }
}
