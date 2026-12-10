package com.example.transactioncompliance.domain;

public record Rule(
        String ruleId,
        String ruleName,
        Severity severity,
        RuleCondition condition) {

    public boolean matches(Transaction transaction) {
        return condition.matches(transaction);
    }
}
