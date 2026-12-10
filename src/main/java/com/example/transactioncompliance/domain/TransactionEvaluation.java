package com.example.transactioncompliance.domain;

import java.util.List;

public record TransactionEvaluation(String transactionId, List<Breach> breachedRules) {

    public TransactionEvaluation {
        breachedRules = List.copyOf(breachedRules);
    }
}
