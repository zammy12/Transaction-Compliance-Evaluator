package com.example.transactioncompliance.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

public record Transaction(
        String transactionId,
        OffsetDateTime timestamp,
        BigDecimal amount,
        Map<String, String> stringFields) {

    public Transaction {
        timestamp = timestamp.withOffsetSameInstant(ZoneOffset.UTC);
        stringFields = Map.copyOf(stringFields);
    }

    public BigDecimal numericValue(String field) {
        return switch (field) {
            case "amount" -> amount;
            case "timestamp.hour" -> BigDecimal.valueOf(timestamp.getHour());
            default -> throw new IllegalArgumentException("Not a numeric transaction field: " + field);
        };
    }

    public String stringValue(String field) {
        if ("transaction_id".equals(field)) {
            return transactionId;
        }
        String value = stringFields.get(field);
        if (value == null) {
            throw new IllegalArgumentException("Not a string transaction field: " + field);
        }
        return value;
    }
}
