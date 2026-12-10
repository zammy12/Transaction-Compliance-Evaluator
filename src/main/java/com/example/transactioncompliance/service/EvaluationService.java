package com.example.transactioncompliance.service;

import com.example.transactioncompliance.config.EvaluatorProperties;
import com.example.transactioncompliance.domain.TransactionEvaluation;
import com.example.transactioncompliance.infrastructure.RuleRepository;
import com.example.transactioncompliance.infrastructure.TransactionRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class EvaluationService {

    private final TransactionRepository transactionRepository;
    private final RuleRepository ruleRepository;
    private final ComplianceEvaluator evaluator;
    private final EvaluatorProperties properties;

    public EvaluationService(
            TransactionRepository transactionRepository,
            RuleRepository ruleRepository,
            ComplianceEvaluator evaluator,
            EvaluatorProperties properties) {
        this.transactionRepository = transactionRepository;
        this.ruleRepository = ruleRepository;
        this.evaluator = evaluator;
        this.properties = properties;
    }

    public List<TransactionEvaluation> evaluate() {
        var transactions = transactionRepository.load(properties.getTransactionsFile());
        var rules = ruleRepository.load(properties.getRulesFile());
        return evaluator.evaluate(transactions, rules);
    }
}
