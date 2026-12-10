package com.example.transactioncompliance.cli;

import com.example.transactioncompliance.service.EvaluationService;
import com.example.transactioncompliance.service.ReportFormatter;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupReportRunner implements ApplicationRunner {

    private final EvaluationService evaluationService;
    private final ReportFormatter reportFormatter;

    public StartupReportRunner(EvaluationService evaluationService, ReportFormatter reportFormatter) {
        this.evaluationService = evaluationService;
        this.reportFormatter = reportFormatter;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        System.out.println(reportFormatter.format(evaluationService.evaluate()));
    }
}
