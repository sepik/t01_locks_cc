## ADDED Requirements

### Requirement: Load test suite covers four scenarios
The test suite SHALL contain exactly four load test scenarios with the following fixed parameters:

| # | threads | transactions | accounts | delayInMillis | retryCount | lock |
|---|---------|-------------|----------|--------------|------------|------|
| 1 | 1 | 1000 | 5 | 0 | 100 | OPTIMISTIC |
| 2 | 1 | 1000 | 5 | 0 | 100 | PESSIMISTIC |
| 3 | 5 | 1000 | 5 | 0 | 100 | OPTIMISTIC |
| 4 | 5 | 1000 | 5 | 0 | 100 | PESSIMISTIC |

#### Scenario: All four scenarios are defined
- **WHEN** the load test class is compiled and run
- **THEN** exactly 4 scenarios SHALL be executed, matching the parameter table above

---

### Requirement: Load test scenario executes in three phases
Each scenario SHALL follow this sequence:
1. **Setup**: Call `POST /transaction/clean` with `{ "accounts": N }`.
2. **Load**: Submit `transactions` tasks through a fixed thread pool of size `threads`. Each task picks two distinct random account IDs from [1..accounts] and calls `POST /transaction`.
3. **Verify**: After all tasks complete, call `GET /transaction/summary` and assert `totalBalance == 0`.

#### Scenario: Total balance is zero after all transfers
- **WHEN** a load test scenario completes (all transaction tasks finish or fail with retry exhaustion)
- **THEN** `GET /transaction/summary` SHALL return `totalBalance=0`

#### Scenario: Thread pool size matches scenario parameter
- **WHEN** a scenario with `threads=5` is executed
- **THEN** the `ExecutorService` SHALL be created with `newFixedThreadPool(5)`

---

### Requirement: Load test collects per-transaction metrics
Each transaction task SHALL record:
- Success or failure
- Elapsed time in milliseconds
- Number of attempts returned in `CreateTransactionResponse.attempts`

#### Scenario: Metrics recorded for every submitted task
- **WHEN** 1000 transaction tasks are submitted
- **THEN** 1000 metric records SHALL be collected (including failures)

---

### Requirement: Load test produces a Markdown report per scenario
After each scenario completes, the test SHALL append a section to `target/load-test-report/report.md` containing:
- Scenario parameters (threads, transactions, accounts, delayInMillis, retryCount, lock)
- Successful transaction count
- Total duration (ms)
- Average transaction duration (ms)
- Average and maximum attempt counts across all successful transactions
- Balance integrity result (PASS / FAIL)

#### Scenario: Report file created after test run
- **WHEN** the test suite completes all 4 scenarios
- **THEN** `target/load-test-report/report.md` SHALL exist and contain 4 scenario sections

#### Scenario: Report shows correct success count
- **WHEN** 1000 transactions are attempted and 950 succeed
- **THEN** the report section SHALL show `Successful transactions: 950`

---

### Requirement: Load tests use TestContainers MySQL
The load tests SHALL use `@Testcontainers` with a `MySQLContainer` to start a real MySQL instance. Spring context SHALL be initialized once per test class (`@SpringBootTest(webEnvironment = RANDOM_PORT)`).

#### Scenario: MySQL container starts before test execution
- **WHEN** the load test class is loaded by JUnit
- **THEN** a MySQL container SHALL be running and the Spring datasource SHALL be connected to it before the first test method executes

#### Scenario: Tests do not depend on external MySQL
- **WHEN** no external MySQL is available on the host
- **THEN** the test suite SHALL still run successfully using the TestContainers-managed container
