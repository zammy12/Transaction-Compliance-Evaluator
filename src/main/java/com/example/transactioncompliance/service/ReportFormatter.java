package com.example.transactioncompliance.service;

import com.example.transactioncompliance.domain.TransactionEvaluation;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ReportFormatter {

    public String format(List<TransactionEvaluation> evaluations) {
        StringBuilder report = new StringBuilder("Transaction\tBreached Rules");
        for (TransactionEvaluation evaluation : evaluations) {
            String breaches = evaluation.breachedRules().stream()
                    .map(breach -> breach.ruleId() + " (" + breach.severity() + ")")
                    .collect(Collectors.joining(", "));
            report.append(System.lineSeparator())
                    .append(evaluation.transactionId())
                    .append('\t')
                    .append(breaches.isEmpty() ? "none" : breaches);
        }
        return report.toString();
    }
}
