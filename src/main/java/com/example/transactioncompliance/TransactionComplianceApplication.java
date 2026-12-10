package com.example.transactioncompliance;

import com.example.transactioncompliance.config.EvaluatorProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(EvaluatorProperties.class)
public class TransactionComplianceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransactionComplianceApplication.class, args);
    }
}
