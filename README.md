# Transaction Compliance Evaluator

A Java 25 / Spring Boot application that evaluates customer-supplied JSON
transactions against CSV compliance rules. It prints a deterministic text
report at startup and exposes the same evaluation through a REST endpoint.
This README is the reviewer-oriented guide to the contract, design, edge
behavior, tests, and known follow-up work.

## What the application does

The application reads `Task-details/transactions.json` and
`Task-details/rules.csv`. Each CSV row is an independent condition applied to
each transaction. It validates the input, compares numeric fields using
`BigDecimal`, applies case-sensitive string comparisons, and evaluates
`timestamp.hour` in UTC. It then prints one result per transaction in input
order, with matching rule IDs sorted ascending and `none` when there are no
matches. It also exposes those results as JSON through Spring MVC.

The application implements the rules supplied in the CSV; it does not invent
additional compliance policy, convert currencies, or rely on a database or
Kafka. The files are read at startup for the report and again for each API
request, so changes to the configured files are reflected by subsequent API
responses.

## Quick start: build, test, and run

Prerequisites: JDK 25 and Maven 3.6.3 or later. Run these commands from the
repository root:

```sh
# Compile, run the unit tests, and verify the Maven build.
mvn clean verify

# Start the application; the report prints during startup.
mvn spring-boot:run
```

The default inputs are `Task-details/transactions.json` and
`Task-details/rules.csv`. The web server remains running after printing the
report. In a second terminal, check the REST endpoint:

```sh
curl --fail-with-body http://localhost:8080/api/evaluations
```

Stop the server with Ctrl+C. More configuration and the executable-jar command
are in [Run and configure](#run-and-configure); the expected console report is
shown in [Verified sample report](#verified-sample-report).

## At a glance

- **Runtime:** Java 25; Spring Boot 3.5.16 (the Spring Boot 3.5 line documents
  compatibility with Java 25).
- **Build:** Maven 3.6.3 or later.
- **Inputs:** a JSON object containing a `transactions` array and a CSV rules
  file.
- **Output:** input transaction order is preserved; breaches are sorted by
  ascending, lexicographic `rule_id`.
- **API:** `GET /api/evaluations` on port 8080 by default.
- **Dependencies:** Spring MVC/Jackson and Apache Commons CSV; no database,
  Kafka broker, or external service is required.

## Design and request flow

The application separates transport, use-case, domain, and file parsing:

1. `StartupReportRunner` invokes the application service when Spring starts.
2. `EvaluationService` loads transactions and rules through repository
   interfaces.
3. `JsonTransactionRepository` and `CsvRuleRepository` validate and convert
   external input into immutable domain records.
4. `ComplianceEvaluator` evaluates every rule independently for each
   transaction and sorts each breach list.
5. `ReportFormatter` produces the required tab-separated console report.
   `EvaluationController` returns the same results as JSON.

| Area | Responsibility |
|---|---|
| `cli` | Print the report during application startup. |
| `web` | MVC endpoint and consistent input-error response. |
| `service` | Load/evaluate orchestration and report formatting. |
| `domain` | Transaction, rule condition, severity, breach, and result records. |
| `infrastructure` | JSON and CSV parsing, validation, and repository adapters. |
| `config` | Configurable input-file paths. |

Amounts and thresholds use `BigDecimal` to avoid floating-point comparison
errors. Parsed timestamps retain their supplied text for string comparisons
and are normalized to UTC for `timestamp.hour` checks. CSV parsing uses Apache
Commons CSV so quoted comma-separated values such as `"IR,KP,SY"` are handled
as one field.

## AI agent workflow and reuse

The repository includes an [`AI-Agents/`](./AI-Agents/README.md) folder with a
reusable engineering-delivery skill. It gives coding agents a consistent
project workflow:

```text
task and repository discovery
    -> requirements and edge-case review
    -> minimal implementation in the project's existing stack
    -> focused tests and end-to-end checks
    -> documentation review and verified handoff
```

The [skill](./AI-Agents/skills/reliable-engineering-delivery/SKILL.md) prompts
agents to inspect project instructions and task rules before coding, verify
runtime/framework compatibility, preserve existing work, consider applicable
malformed-input and integration cases, and keep the README consistent with
implemented and tested behavior. It is intentionally generic: it does not
define this application's compliance rules, require Kafka, or add a runtime
dependency to the application.

For this repository, [`.github/copilot-instructions.md`](./.github/copilot-instructions.md)
points Copilot to the skill for implementation tasks. To reuse it in another
project, bring the `AI-Agents/` folder into that repository and register or
reference its `SKILL.md` using that project's agent platform. A skill file is
workflow guidance; it does not launch or coordinate agent processes by itself,
and custom-folder discovery is not automatic for every agent platform. The
task brief, project-specific instructions, and user requirements remain the
source of truth for each implementation.

## Input and rule contract

Transactions use the fields in `Task-details/transactions.json`:
`transaction_id`, `timestamp`, `amount`, `currency`, `country`, `customer_id`,
`account_type`, and `transaction_type`. Each CSV rule uses the required columns
`rule_id`, `rule_name`, `field`, `operator`, `value`, and `severity`.

Supported rule fields:

- Numeric: `amount`, `timestamp.hour`
- String: `transaction_id`, `timestamp`, `currency`, `country`, `customer_id`,
  `account_type`, `transaction_type`

Supported operators are `gt`, `lt`, `eq`, `neq`, and `in`. `gt` and `lt` are
strict numeric comparisons and apply only to numeric fields. `eq`, `neq`, and
`in` are case-sensitive string comparisons. `in` values are comma-separated;
spaces around list items are trimmed. Severity must be exactly `LOW`, `MEDIUM`,
`HIGH`, or `CRITICAL`.

The application implements only the supplied rule semantics: it does not
convert currencies, normalize country/currency codes, infer new compliance
policy, or apply additional amount limits.

## Run and configure

Install JDK 25 and Maven, then run from the repository root:

```sh
java -version
mvn -version
mvn spring-boot:run
```

The default files are:

- [`Task-details/transactions.json`](./Task-details/transactions.json)
- [`Task-details/rules.csv`](./Task-details/rules.csv)

The full assignment requirements are in
[`Task-details/candidate-brief.md`](./Task-details/candidate-brief.md).

Override the paths and HTTP port with environment variables:

```sh
TRANSACTIONS_FILE=/path/to/transactions.json \
RULES_FILE=/path/to/rules.csv \
PORT=8080 \
mvn spring-boot:run
```

The application starts an HTTP server and prints the text report once during
startup. Invalid input prevents successful startup rather than printing a
partial report. To create the executable jar:

```sh
mvn clean package
java -jar target/transaction-compliance-evaluator-1.0.0.jar
```

### REST response

`GET http://localhost:8080/api/evaluations` returns a JSON array in transaction
input order. Each result contains `transactionId` and `breachedRules`; each
breach contains `ruleId` and `severity`.

Example:

```json
[
  {
    "transactionId": "TXN001",
    "breachedRules": [
      { "ruleId": "R001", "severity": "HIGH" },
      { "ruleId": "R003", "severity": "MEDIUM" },
      { "ruleId": "R006", "severity": "MEDIUM" }
    ]
  }
]
```

For a quick local check:

```sh
curl --fail-with-body http://localhost:8080/api/evaluations
```

Invalid input encountered by the endpoint returns HTTP 422 with an `error`
message. Missing/unreadable files and malformed input are not treated as an
empty successful evaluation.

## Verified sample report

Run the application from the repository root with the supplied files to produce
the report below. Columns are spaced here for readability; the actual output
uses a literal tab as the separator.

```text
Transaction    Breached Rules
TXN001         R001 (HIGH), R003 (MEDIUM), R006 (MEDIUM)
TXN002         R002 (HIGH), R005 (LOW), R007 (LOW), R008 (LOW)
TXN003         R005 (LOW)
TXN004         R001 (HIGH), R002 (HIGH), R003 (MEDIUM), R006 (MEDIUM), R007 (LOW)
TXN005         R002 (HIGH), R008 (LOW)
TXN006         R005 (LOW)
TXN007         R001 (HIGH), R004 (CRITICAL), R006 (MEDIUM), R007 (LOW)
TXN008         R001 (HIGH), R002 (HIGH), R003 (MEDIUM), R006 (MEDIUM), R007 (LOW), R008 (LOW)
```

The actual separator is a tab. `TXN006` demonstrates the strict hour boundary:
its UTC hour is 22, so it does not breach `timestamp.hour gt 22`.

## Edge cases and failure behavior

| Case | Current behavior |
|---|---|
| Missing/null required transaction field, non-object transaction, wrong root shape, or non-array `transactions` | Reject the input with a descriptive error. |
| Empty transaction array | Valid; the printed report contains the header and no transaction rows. |
| Missing/blank string field or non-string value | Reject the transaction. Non-blank transaction string values are preserved rather than case-folded or trimmed. |
| Missing timezone, invalid ISO-8601 timestamp | Reject the transaction. Offsets are accepted; the hour rule uses the UTC-converted hour. String rules on `timestamp` compare the original input text exactly. |
| Numeric amount supplied as a string, null, or other non-number | Reject the transaction. Valid JSON numbers are converted to `BigDecimal`. No currency conversion or non-negative amount policy is added. |
| Duplicate transaction ID or rule ID | Reject the input; IDs are not silently merged. |
| Exact numeric threshold | `gt`/`lt` are strict: equality is not a breach. |
| `timestamp.hour` rule with a fractional or out-of-range threshold | Reject the rule; the threshold must be an integer from 0 through 23. |
| String matching with different letter case | No match; comparisons are case-sensitive. Transaction values are not normalized. |
| `in` values with surrounding spaces or an empty list item | Trim each item; reject an empty item. CSV quoting is required when the list contains commas. |
| Unsupported field/operator or operator incompatible with field type | Reject the rule rather than skipping it. |
| Missing required CSV header, duplicate header, short/long data row, empty required cell, or unsupported severity | Reject the rules file. Extra CSV columns are accepted and ignored. |
| Unknown JSON property | Ignore it; the documented required transaction fields are still validated. |
| Valid header-only rules CSV | Valid empty rule set; each input transaction has no breaches (`none` in text output). |
| Invalid input during startup | Fail startup; do not emit a partial report. |
| Invalid input on the API | Return HTTP 422 with an explanatory error body. |

Input validation intentionally does not enforce ISO currency/country formats,
business-specific amount ranges, or currency conversion because those
requirements are not in the supplied brief.

## Tests and verification

Run the test suite:

```sh
mvn test
```

Run the full clean verification lifecycle:

```sh
mvn clean verify
```

The current JUnit suite has seven tests covering strict numeric boundaries,
rule ordering, UTC-hour conversion, `none` formatting, loading the supplied
fixtures, the complete expected sample report, timezone validation, and
duplicate rule IDs. The packaged application was also smoke-tested: it printed
the expected startup report and returned eight evaluations from the REST
endpoint.

Test sources:

- [`ComplianceEvaluatorTest`](./src/test/java/com/example/transactioncompliance/ComplianceEvaluatorTest.java)
- [`InputRepositoryTest`](./src/test/java/com/example/transactioncompliance/InputRepositoryTest.java)

## Known limitations

- The application loads both input files into memory; very large files would
  need streaming or explicit size limits.
- The endpoint is read-only and evaluates the configured files on each
  request. It does not accept uploads or persist results.
- JUnit tests cover core evaluation and representative invalid inputs. HTTP
  error responses and additional malformed JSON/CSV variants are not yet
  covered by automated integration tests.
- No Kafka, database, authentication, currency conversion, audit persistence,
  or production monitoring is included; none is required by the take-home
  brief.

## Next steps

The current implementation is intentionally scoped to the take-home contract.
If I continued the work, I would prioritize it in stages rather than introduce
infrastructure or policy without a product requirement.

### 1. Close the most important test gaps

- Add MVC integration tests for the successful JSON response and HTTP 422
  error body, including a missing file and malformed input.
- Expand parser tests for malformed JSON roots, missing/null/wrong-type fields,
  invalid amounts, duplicate transaction IDs, missing/duplicate CSV headers,
  inconsistent CSV row widths, invalid operators/severities, and empty or
  malformed `in` lists.
- Exercise every operator at its strict boundary, with positive and negative
  matches, case differences, rule ordering, an empty transaction array, and a
  valid header-only rules file.
- Add a test that verifies the startup report is not partially written when
  either input file fails validation.

### 2. Clarify operating modes and configuration

- Separate batch-only execution from the HTTP server so a scheduled job does
  not need to bind a network port.
- Validate input paths and runtime configuration early, and make the selected
  files and active mode visible in safe startup diagnostics.
- Document and test behavior when files change during operation. The current
  implementation reloads both files for each API request; a future design
  should choose explicitly between reload-per-request and an atomically
  refreshed immutable snapshot.

### 3. Prepare for larger inputs and production operation

- Establish expected file-size and request-volume limits. If the measured
  workload requires it, use streaming parsing, bounded input sizes, and
  performance tests before adding caching or concurrency.
- Add structured operational metrics and health checks only when there is a
  deployment environment to support them. Avoid logging raw transaction data
  or other sensitive values.
- If exposed beyond a trusted local environment, define authentication,
  authorization, transport security, and audit/retention requirements before
  exposing transaction results.
- Add a CI build pinned to the supported Java version, reproducible packaging,
  and dependency/security checks appropriate to the deployment.

### 4. Evolve rules and integrations only from requirements

- If compliance policy needs lifecycle management, first agree on rule
  ownership, schema/versioning, activation dates, auditability, and how a
  reviewer can explain a match. Keep those decisions out of the evaluator
  until the policy contract is defined.
- Currency conversion, country-code normalization, and amount limits require
  explicit business definitions and authoritative data sources; they should
  not be inferred from sample rules.
- Kafka or another event broker is not part of this solution. If asynchronous
  publishing becomes a requirement, define the event schema, key/order
  guarantees, idempotency, retry and dead-letter behavior, and consumer
  compatibility first, then test those delivery guarantees with the project's
  broker test setup.

## Tools and time

- Java 25, Spring Boot 3.5.16, Maven, Apache Commons CSV, and JUnit 5.
- AI assistant: Copilot SDK in VS Code.
- Time taken: approximately 45 minutes, including implementation and validation.
