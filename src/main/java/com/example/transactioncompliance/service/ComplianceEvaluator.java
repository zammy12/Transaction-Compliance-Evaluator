package com.example.transactioncompliance.service;

import com.example.transactioncompliance.domain.Breach;
import com.example.transactioncompliance.domain.Rule;
import com.example.transactioncompliance.domain.Transaction;
import com.example.transactioncompliance.domain.TransactionEvaluation;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ComplianceEvaluator {

    public List<TransactionEvaluation> evaluate(List<Transaction> transactions, List<Rule> rules) {
        List<Rule> orderedRules = rules.stream()
                .sorted(Comparator.comparing(Rule::ruleId))
                .toList();

        return transactions.stream()
                .map(transaction -> new TransactionEvaluation(
                        transaction.transactionId(),
                        orderedRules.stream()
                                .filter(rule -> rule.matches(transaction))
                                .map(rule -> new Breach(rule.ruleId(), rule.severity()))
                                .toList()))
                .toList();
    }
}
