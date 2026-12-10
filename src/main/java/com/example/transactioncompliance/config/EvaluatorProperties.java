package com.example.transactioncompliance.config;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "evaluator")
public class EvaluatorProperties {

    private Path transactionsFile = Path.of("Task-details/transactions.json");
    private Path rulesFile = Path.of("Task-details/rules.csv");

    public Path getTransactionsFile() {
        return transactionsFile;
    }

    public void setTransactionsFile(Path transactionsFile) {
        this.transactionsFile = transactionsFile;
    }

    public Path getRulesFile() {
        return rulesFile;
    }

    public void setRulesFile(Path rulesFile) {
        this.rulesFile = rulesFile;
    }
}
