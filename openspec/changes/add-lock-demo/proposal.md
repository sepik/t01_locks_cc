## Why

This is an educational project to implement and compare optimistic vs pessimistic locking strategies in Spring Boot / Hibernate, measure their performance under concurrent load, and produce a comparative summary report.

## What Changes

- Implement `Balance` entity with two repository variants: one using `@Version` (optimistic lock) and one using `SELECT ... FOR UPDATE` (pessimistic lock)
- Implement `Transaction` and `BalanceHist` entities for audit trail
- Implement `TransactionService` with `clean`, `create`, and `summary` operations
- Implement `TransactionController` that satisfies the generated `TransactionApi` interface, with configurable retry on transient errors (OptimisticLockException, deadlock)
- Implement load tests (TestContainers + JUnitPerf) for 4 scenarios comparing lock types and concurrency levels
- Generate a Markdown performance report per test run

## Capabilities

### New Capabilities

- `transaction-locking`: Core domain — Balance transfer with optimistic and pessimistic locking, retry on transient failures, and full audit trail (Transaction + BalanceHist)
- `load-testing`: Concurrent load test suite comparing locking strategies across thread counts and producing a structured Markdown report

### Modified Capabilities

## Impact

- New Spring Boot application (no existing code to break)
- Entities: `Balance`, `Transaction`, `BalanceHist`
- Repositories: `OptimisticBalanceRepository`, `PessimisticBalanceRepository`
- Service: `TransactionService`
- Controller: `TransactionController` implementing generated `TransactionApi`
- Dependencies: Spring Data JPA, Hibernate, MySQL, TestContainers, JUnitPerf (or manual thread pool)
- DDL: `database/ddl.sql`
- API contract: `src/main/resources/api/transaction.tsp` → generated sources
