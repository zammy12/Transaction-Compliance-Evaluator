package com.example.transactioncompliance.domain;

import java.math.BigDecimal;
import java.util.List;

public sealed interface RuleCondition
        permits RuleCondition.NumericComparison,
                RuleCondition.TextComparison,
                RuleCondition.Membership {

    boolean matches(Transaction transaction);

    enum Operator {
        GT,
        LT,
        EQ,
        NEQ,
        IN
    }

    record NumericComparison(String field, Operator operator, BigDecimal expected)
            implements RuleCondition {

        @Override
        public boolean matches(Transaction transaction) {
            int comparison = transaction.numericValue(field).compareTo(expected);
            return operator == Operator.GT ? comparison > 0 : comparison < 0;
        }
    }

    record TextComparison(String field, Operator operator, String expected)
            implements RuleCondition {

        @Override
        public boolean matches(Transaction transaction) {
            boolean equal = transaction.stringValue(field).equals(expected);
            return operator == Operator.EQ ? equal : !equal;
        }
    }

    record Membership(String field, List<String> expected) implements RuleCondition {

        public Membership {
            expected = List.copyOf(expected);
        }

        @Override
        public boolean matches(Transaction transaction) {
            return expected.contains(transaction.stringValue(field));
        }
    }
}
