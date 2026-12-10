package com.example.transactioncompliance.infrastructure;

import com.example.transactioncompliance.domain.Transaction;
import java.nio.file.Path;
import java.util.List;

public interface TransactionRepository {

    List<Transaction> load(Path path);
}
