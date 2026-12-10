package com.example.transactioncompliance.web;

import com.example.transactioncompliance.domain.TransactionEvaluation;
import com.example.transactioncompliance.service.EvaluationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/evaluations")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping
    public List<TransactionEvaluation> evaluate() {
        return evaluationService.evaluate();
    }
}
