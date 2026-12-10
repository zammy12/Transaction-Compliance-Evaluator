package com.example.transactioncompliance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.transactioncompliance.exception.InputDataException;
import com.example.transactioncompliance.infrastructure.CsvRuleRepository;
import com.example.transactioncompliance.infrastructure.JsonTransactionRepository;
import com.example.transactioncompliance.service.ComplianceEvaluator;
import com.example.transactioncompliance.service.ReportFormatter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InputRepositoryTest {

    @TempDir
    Path temporaryDirectory;

    private final JsonTransactionRepository transactionRepository =
            new JsonTransactionRepository(new ObjectMapper());
    private final CsvRuleRepository ruleRepository = new CsvRuleRepository();

    @Test
    void readsTheProvidedInputFiles() {
        var transactions = transactionRepository.load(Path.of("Task-details/transactions.json"));
        var rules = ruleRepository.load(Path.of("Task-details/rules.csv"));

        assertEquals(8, transactions.size());
        assertEquals(8, rules.size());
    }

    @Test
    void producesTheExpectedReportForTheProvidedFiles() {
        var transactions = transactionRepository.load(Path.of("Task-details/transactions.json"));
        var rules = ruleRepository.load(Path.of("Task-details/rules.csv"));
        var evaluations = new ComplianceEvaluator().evaluate(transactions, rules);
        String report = new ReportFormatter().format(evaluations);

        assertEquals(String.join(System.lineSeparator(),
                "Transaction\tBreached Rules",
                "TXN001\tR001 (HIGH), R003 (MEDIUM), R006 (MEDIUM)",
                "TXN002\tR002 (HIGH), R005 (LOW), R007 (LOW), R008 (LOW)",
                "TXN003\tR005 (LOW)",
                "TXN004\tR001 (HIGH), R002 (HIGH), R003 (MEDIUM), R006 (MEDIUM), R007 (LOW)",
                "TXN005\tR002 (HIGH), R008 (LOW)",
                "TXN006\tR005 (LOW)",
                "TXN007\tR001 (HIGH), R004 (CRITICAL), R006 (MEDIUM), R007 (LOW)",
                "TXN008\tR001 (HIGH), R002 (HIGH), R003 (MEDIUM), R006 (MEDIUM), R007 (LOW), R008 (LOW)"),
                report);
    }

    @Test
    void rejectsTimezoneNaiveTransactionTimestamps() throws Exception {
        Path input = temporaryDirectory.resolve("transactions.json");
        Files.writeString(input, """
                {"transactions":[
                  {"transaction_id":"TXN1","timestamp":"2024-01-01T22:00:00",
                   "amount":100,"currency":"USD","country":"US","customer_id":"C1",
                   "account_type":"PERSONAL","transaction_type":"PAYMENT"}
                ]}
                """);

        InputDataException exception = assertThrows(
                InputDataException.class, () -> transactionRepository.load(input));

        assertTrue(exception.getMessage().contains("include a timezone"));
    }

    @Test
    void rejectsDuplicateRuleIds() throws Exception {
        Path input = temporaryDirectory.resolve("rules.csv");
        Files.writeString(input, """
                rule_id,rule_name,field,operator,value,severity
                R001,one,country,eq,US,LOW
                R001,two,country,eq,IR,HIGH
                """);

        InputDataException exception = assertThrows(
                InputDataException.class, () -> ruleRepository.load(input));

        assertTrue(exception.getMessage().contains("duplicate rule_id"));
    }
}
