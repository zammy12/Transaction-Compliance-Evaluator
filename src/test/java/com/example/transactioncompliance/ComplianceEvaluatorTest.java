package com.example.transactioncompliance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.transactioncompliance.domain.Breach;
import com.example.transactioncompliance.domain.Rule;
import com.example.transactioncompliance.domain.RuleCondition;
import com.example.transactioncompliance.domain.RuleCondition.Operator;
import com.example.transactioncompliance.domain.Severity;
import com.example.transactioncompliance.domain.Transaction;
import com.example.transactioncompliance.domain.TransactionEvaluation;
import com.example.transactioncompliance.service.ComplianceEvaluator;
import com.example.transactioncompliance.service.ReportFormatter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ComplianceEvaluatorTest {

    private final ComplianceEvaluator evaluator = new ComplianceEvaluator();

    @Test
    void comparesAmountsStrictlyAndSortsBreachesByRuleId() {
        Transaction transaction = transaction("TXN1", "2024-01-01T22:00:00Z", "1000");
        List<Rule> rules = List.of(
                new Rule("R002", "exact", Severity.LOW,
                        new RuleCondition.NumericComparison("amount", Operator.GT, new BigDecimal("1000"))),
                new Rule("R010", "country", Severity.HIGH,
                        new RuleCondition.TextComparison("country", Operator.EQ, "US")),
                new Rule("R001", "small", Severity.MEDIUM,
                        new RuleCondition.NumericComparison("amount", Operator.LT, new BigDecimal("1001"))));

        List<TransactionEvaluation> results = evaluator.evaluate(List.of(transaction), rules);

        assertEquals(
                List.of(new Breach("R001", Severity.MEDIUM), new Breach("R010", Severity.HIGH)),
                results.get(0).breachedRules());
    }

    @Test
    void evaluatesTimestampHourInUtc() {
        Transaction transaction = transaction("TXN1", "2024-01-02T00:30:00+02:00", "100");
        Rule rule = new Rule(
                "R001",
                "utc-hour",
                Severity.LOW,
                new RuleCondition.NumericComparison("timestamp.hour", Operator.LT, BigDecimal.valueOf(23)));

        assertEquals(22, transaction.timestamp().getHour());
        assertEquals(1, evaluator.evaluate(List.of(transaction), List.of(rule))
                .get(0).breachedRules().size());
    }

    @Test
    void formatsTransactionsWithoutBreachesAsNone() {
        ReportFormatter formatter = new ReportFormatter();

        assertEquals(
                "Transaction\tBreached Rules" + System.lineSeparator() + "TXN1\tnone",
                formatter.format(List.of(new TransactionEvaluation("TXN1", List.of()))));
    }

    private Transaction transaction(String id, String timestamp, String amount) {
        return new Transaction(
                id,
                OffsetDateTime.parse(timestamp),
                new BigDecimal(amount),
                Map.of(
                        "currency", "USD",
                        "country", "US",
                        "customer_id", "CUST1",
                        "account_type", "PERSONAL",
                        "transaction_type", "PAYMENT"));
    }
}
