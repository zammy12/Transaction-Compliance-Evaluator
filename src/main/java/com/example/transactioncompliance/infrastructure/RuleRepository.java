package com.example.transactioncompliance.infrastructure;

import com.example.transactioncompliance.domain.Rule;
import java.nio.file.Path;
import java.util.List;

public interface RuleRepository {

    List<Rule> load(Path path);
}
