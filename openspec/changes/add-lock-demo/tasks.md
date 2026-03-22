## 1. Domain Entities

- [x] 1.1 Create `Balance` entity (`ACCOUNT_ID`, `BALANCE`, `VERSION` with `@Version`) in `domain.model`
- [x] 1.2 Create `Transaction` entity (`TRANS_ID`, `ACCOUNT1_ID`, `ACCOUNT2_ID`, `TRANS_DT`, `AMOUNT`) in `domain.model`
- [x] 1.3 Create `BalanceHist` entity (`HIST_ID`, `TRANS_ID`, `ACCOUNT_ID`, `BALANCE_BEFORE`, `BALANCE_AFTER`) in `domain.model`

## 2. JPA Repositories

- [x] 2.1 Create `BalanceJpaRepository` extending `JpaRepository<Balance, Long>` with `@Lock(OPTIMISTIC)` default
- [x] 2.2 Create `PessimisticBalanceRepository` with `findByIdForUpdate(@Param id)` using `@Lock(PESSIMISTIC_WRITE)` and `@Query`
- [x] 2.3 Create `TransactionJpaRepository` extending `JpaRepository<Transaction, Long>` with `sumAllBalance()` and `count()` queries
- [x] 2.4 Create `BalanceHistJpaRepository` extending `JpaRepository<BalanceHist, Long>`
- [x] 2.5 Create `BalanceRepositoryFactory` that returns the correct repository implementation based on `LockType`

## 3. Application Service

- [x] 3.1 Define `TransactionServicePort` interface with methods `clean(int accounts)`, `create(CreateTransactionRequest, int retryCount): CreateResult`, `summary(): TransactionSummary`
- [x] 3.2 Implement `TransactionServiceImpl.clean()`: `TRUNCATE` `BALANCE_HIST`, `TRANSACTION`, `BALANCE` (FK-safe order via native queries); insert N `Balance` rows with balance=0
- [x] 3.3 Implement `TransactionServiceImpl.create()`: lock-ordered balance reads, sleep `delayInMillis` between reads and write, debit/credit, persist `Transaction` and 2× `BalanceHist`
- [x] 3.4 Add retry loop in `create()` catching `OptimisticLockException` and `CannotAcquireLockException`, up to `retryCount` retries; return actual attempt count
- [x] 3.5 Implement `TransactionServiceImpl.summary()`: return sum of balances and transaction count

## 4. Web Controller

- [x] 4.1 Create `TransactionController` implementing generated `TransactionApi`
- [x] 4.2 Implement `create()`: delegate to service, map result to `CreateTransactionResponse` (include `attempts`)
- [x] 4.3 Implement `clean()`: delegate to service, return `204 No Content`
- [x] 4.4 Implement `summary()`: delegate to service, return `200` with `TransactionSummary`
- [x] 4.5 Add `@ExceptionHandler` / `@ControllerAdvice` for `IllegalArgumentException` → 400, business exceptions → 422, unhandled → 500

## 5. Configuration

- [x] 5.1 Create `application.yml` with datasource (MySQL), JPA/Hibernate settings (`ddl-auto=validate`), and actuator config
- [x] 5.2 Create `application-test.yml` overriding datasource for TestContainers (dynamic URL via `@DynamicPropertySource`)
- [x] 5.3 Verify `mvn generate-sources` compiles TypeSpec → OpenAPI → Java without errors

## 6. Database

- [x] 6.1 Verify `database/ddl.sql` is applied via TestContainers init script or Flyway/Liquibase in test scope
- [x] 6.2 Confirm `BALANCE.VERSION` column and FK constraints match entity mappings

## 7. Unit Tests

- [x] 7.1 Write `TransactionServiceImplTest` with mocked repositories covering: successful transfer, optimistic retry, retry exhaustion, clean, summary
- [x] 7.2 Write `BalanceRepositoryFactoryTest` verifying correct implementation returned for each `LockType`

## 8. Load Tests

- [x] 8.1 Create `LoadTestBase` abstract class: `@SpringBootTest(webEnvironment=RANDOM_PORT)`, `@Testcontainers`, `MySQLContainer` with DDL init script, `WebTestClient` setup
- [x] 8.2 Implement `LoadTestRunner` utility: accepts scenario params, runs `clean`, submits N tasks via `ExecutorService.invokeAll`, collects `TaskResult` (success, durationMs, attempts)
- [x] 8.3 Implement `MarkdownReportWriter`: appends scenario section to `target/load-test-report/report.md` with all required metrics
- [x] 8.4 Create `LockingLoadIT` with 4 test methods (scenarios 1–4), each calling `LoadTestRunner` then `MarkdownReportWriter`, asserting `totalBalance == 0`
- [ ] 8.5 Verify report file is generated at `target/load-test-report/report.md` after `mvn verify`

## 9. Validation & Review

- [ ] 9.1 Run `mvn verify` — all unit tests and load tests pass
- [ ] 9.2 Review generated `target/load-test-report/report.md` for correctness and completeness
- [ ] 9.3 Manually verify deadlock prevention: run scenario 3 (5 threads, optimistic) and confirm no permanent deadlock failures in logs
