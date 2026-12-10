package com.example.transactioncompliance.infrastructure;

import com.example.transactioncompliance.domain.Rule;
import com.example.transactioncompliance.domain.RuleCondition;
import com.example.transactioncompliance.domain.RuleCondition.Operator;
import com.example.transactioncompliance.domain.Severity;
import com.example.transactioncompliance.exception.InputDataException;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Repository;

@Repository
public class CsvRuleRepository implements RuleRepository {

    private static final List<String> REQUIRED_COLUMNS =
            List.of("rule_id", "rule_name", "field", "operator", "value", "severity");
    private static final Set<String> NUMERIC_FIELDS = Set.of("amount", "timestamp.hour");
    private static final Set<String> STRING_FIELDS =
            Set.of("transaction_id", "timestamp", "currency", "country", "customer_id",
                    "account_type", "transaction_type");

    @Override
    public List<Rule> load(Path path) {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
                CSVParser parser = CSVFormat.DEFAULT.builder().setTrim(true).build().parse(reader)) {
            Iterator<CSVRecord> records = parser.iterator();
            if (!records.hasNext()) {
                throw new InputDataException("Rules file is empty");
            }

            CSVRecord headerRecord = records.next();
            List<String> headers = new ArrayList<>();
            Set<String> uniqueHeaders = new HashSet<>();
            for (String header : headerRecord) {
                if (!uniqueHeaders.add(header)) {
                    throw new InputDataException("Rules file contains duplicate column '" + header + "'");
                }
                headers.add(header);
            }
            if (!headers.containsAll(REQUIRED_COLUMNS)) {
                Set<String> missing = new HashSet<>(REQUIRED_COLUMNS);
                missing.removeAll(headers);
                throw new InputDataException("Rules file is missing columns: " + String.join(", ", missing));
            }

            List<Rule> rules = new ArrayList<>();
            Set<String> ruleIds = new HashSet<>();
            while (records.hasNext()) {
                CSVRecord record = records.next();
                long line = record.getRecordNumber() + 1;
                if (record.size() != headers.size()) {
                    throw new InputDataException("Rules file line " + line + ": wrong number of columns");
                }
                String ruleId = value(record, headers, "rule_id", line);
                String ruleName = value(record, headers, "rule_name", line);
                String field = value(record, headers, "field", line);
                String operatorText = value(record, headers, "operator", line);
                String rawValue = value(record, headers, "value", line);
                String severityText = value(record, headers, "severity", line);

                if (!ruleIds.add(ruleId)) {
                    throw new InputDataException("Rules file line " + line + ": duplicate rule_id '" + ruleId + "'");
                }
                Operator operator = parseOperator(operatorText, line);
                Severity severity = parseSeverity(severityText, line);
                RuleCondition condition = parseCondition(field, operator, rawValue, line);
                rules.add(new Rule(ruleId, ruleName, severity, condition));
            }
            return List.copyOf(rules);
        } catch (IOException | UncheckedIOException exception) {
            throw new InputDataException(
                    "Cannot read rules file " + path + ": " + exception.getMessage(), exception);
        }
    }

    private String value(CSVRecord record, List<String> headers, String column, long line) {
        String value = record.get(headers.indexOf(column)).trim();
        if (value.isEmpty()) {
            throw new InputDataException("Rules file line " + line + ": '" + column + "' must not be empty");
        }
        return value;
    }

    private Operator parseOperator(String value, long line) {
        return switch (value) {
            case "gt" -> Operator.GT;
            case "lt" -> Operator.LT;
            case "eq" -> Operator.EQ;
            case "neq" -> Operator.NEQ;
            case "in" -> Operator.IN;
            default -> throw new InputDataException(
                    "Rules file line " + line + ": unsupported operator '" + value + "'");
        };
    }

    private Severity parseSeverity(String value, long line) {
        try {
            return Severity.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new InputDataException(
                    "Rules file line " + line + ": unsupported severity '" + value + "'", exception);
        }
    }

    private RuleCondition parseCondition(String field, Operator operator, String value, long line) {
        if (NUMERIC_FIELDS.contains(field)) {
            if (operator != Operator.GT && operator != Operator.LT) {
                throw new InputDataException(
                        "Rules file line " + line + ": numeric field '" + field
                                + "' supports gt and lt only");
            }
            BigDecimal expected;
            try {
                expected = new BigDecimal(value);
            } catch (NumberFormatException exception) {
                throw new InputDataException(
                        "Rules file line " + line + ": '" + field + "' requires a numeric value", exception);
            }
            if (field.equals("timestamp.hour")
                    && (expected.stripTrailingZeros().scale() > 0
                            || expected.compareTo(BigDecimal.ZERO) < 0
                            || expected.compareTo(BigDecimal.valueOf(23)) > 0)) {
                throw new InputDataException(
                        "Rules file line " + line + ": timestamp.hour must be an integer from 0 to 23");
            }
            return new RuleCondition.NumericComparison(field, operator, expected);
        }

        if (!STRING_FIELDS.contains(field)) {
            throw new InputDataException("Rules file line " + line + ": unsupported field '" + field + "'");
        }
        if (operator == Operator.GT || operator == Operator.LT) {
            throw new InputDataException(
                    "Rules file line " + line + ": " + operator.name().toLowerCase(Locale.ROOT)
                            + " requires amount or timestamp.hour");
        }
        if (operator == Operator.IN) {
            List<String> values = java.util.Arrays.stream(value.split(",", -1))
                    .map(String::trim)
                    .toList();
            if (values.stream().anyMatch(String::isEmpty)) {
                throw new InputDataException(
                        "Rules file line " + line + ": in requires non-empty list values");
            }
            return new RuleCondition.Membership(field, values);
        }
        return new RuleCondition.TextComparison(field, operator, value);
    }
}
