package com.example.transactioncompliance.infrastructure;

import com.example.transactioncompliance.domain.Transaction;
import com.example.transactioncompliance.exception.InputDataException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Repository;

@Repository
public class JsonTransactionRepository implements TransactionRepository {

    private static final List<String> STRING_FIELDS =
            List.of("timestamp", "currency", "country", "customer_id", "account_type", "transaction_type");
    private static final Set<String> REQUIRED_FIELDS =
            Set.of("transaction_id", "timestamp", "amount", "currency", "country",
                    "customer_id", "account_type", "transaction_type");

    private final ObjectMapper objectMapper;

    public JsonTransactionRepository(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public List<Transaction> load(Path path) {
        JsonNode root;
        try {
            root = objectMapper.readTree(path.toFile());
        } catch (IOException exception) {
            throw new InputDataException("Cannot read transactions file " + path + ": "
                    + exception.getMessage(), exception);
        }

        JsonNode transactionNodes = root == null ? null : root.get("transactions");
        if (transactionNodes == null || !transactionNodes.isArray()) {
            throw new InputDataException("Transactions file must contain a 'transactions' array");
        }

        List<Transaction> transactions = new ArrayList<>();
        Set<String> transactionIds = new HashSet<>();
        for (int index = 0; index < transactionNodes.size(); index++) {
            JsonNode node = transactionNodes.get(index);
            String location = "transaction " + (index + 1);
            if (!node.isObject()) {
                throw new InputDataException(location + ": expected an object");
            }
            for (String field : REQUIRED_FIELDS) {
                if (!node.has(field) || node.get(field).isNull()) {
                    throw new InputDataException(location + ": missing required field '" + field + "'");
                }
            }

            String transactionId = requiredText(node, "transaction_id", location);
            if (!transactionIds.add(transactionId)) {
                throw new InputDataException(location + ": duplicate transaction_id '" + transactionId + "'");
            }
            Map<String, String> stringFields = new java.util.HashMap<>();
            for (String field : STRING_FIELDS) {
                stringFields.put(field, requiredText(node, field, location));
            }
            OffsetDateTime timestamp;
            try {
                timestamp = OffsetDateTime.parse(stringFields.get("timestamp"));
            } catch (DateTimeParseException exception) {
                throw new InputDataException(
                        location + ": timestamp must be ISO 8601 and include a timezone", exception);
            }

            JsonNode amountNode = node.get("amount");
            if (!amountNode.isNumber()) {
                throw new InputDataException(location + ": amount must be a number");
            }
            BigDecimal amount = amountNode.decimalValue();

            transactions.add(new Transaction(transactionId, timestamp, amount, stringFields));
        }
        return List.copyOf(transactions);
    }

    private String requiredText(JsonNode node, String field, String location) {
        JsonNode value = node.get(field);
        if (!value.isTextual() || value.textValue().isBlank()) {
            throw new InputDataException(location + ": '" + field + "' must be a non-empty string");
        }
        return value.textValue();
    }
}
