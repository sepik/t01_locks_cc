## Context

New Spring Boot 4.0.2 / Java 25 application (no legacy code). The project demonstrates and benchmarks optimistic vs. pessimistic locking for concurrent balance transfers. The API contract is code-generated from TypeSpec → OpenAPI → `openapi-generator-maven-plugin`; the controller must implement the generated `TransactionApi` interface. Database is MySQL (DDL already defined). The generated DTO classes and `TransactionApi` interface must not be modified.

## Goals / Non-Goals

**Goals:**
- Implement the full `TransactionService` lifecycle: `clean`, `create`, `summary`
- Two `Balance` repository strategies: `@Version` optimistic and `SELECT … FOR UPDATE` pessimistic
- Per-request retry in the controller for transient failures (OptimisticLockException, deadlock), returning actual attempt count in the response
- Load tests (4 scenarios) using TestContainers + ExecutorService, producing per-run Markdown report files
- Deadlock prevention via consistent lock-ordering (lower `accountId` always acquired first)

**Non-Goals:**
- Redis caching, Project Reactor / reactive stack (pom includes these but they are not part of this feature)
- Authentication, authorization, multi-tenancy
- Production deployment, CI/CD pipeline changes

## Decisions

### 1. Repository strategy selection

**Decision**: Define a `BalanceRepository` port interface with `findByIdForUpdate(id)` and `findById(id)` methods. Two implementations: `OptimisticBalanceRepository` (plain `JpaRepository.findById` — conflict caught at flush via `@Version`) and `PessimisticBalanceRepository` (`@Lock(LockModeType.PESSIMISTIC_WRITE)` query). A `BalanceRepositoryFactory` selects the implementation by `LockType` at runtime.

**Why over a single repo with conditional lock**: Keeps each implementation simple and independently testable. Avoids conditional branching in the service hot path.

### 2. Retry location

**Decision**: Retry loop lives inside `TransactionService.create()`. The service method takes `retryCount` as a parameter, catches `OptimisticLockException`, `CannotAcquireLockException` (deadlock / lock timeout), and retries up to `retryCount` times. The service returns the actual attempt count; the controller forwards it in `CreateTransactionResponse.attempts`.

**Why not Spring @Retryable**: `@Retryable` does not easily expose the number of attempts to the caller. A manual loop gives full control and keeps the response contract clean.

### 3. Deadlock prevention ordering

**Decision**: In `TransactionService.create()`, always acquire the lock for `min(accountId1, accountId2)` first, then the higher one. This is enforced unconditionally regardless of lock type.

**Why**: Consistent lock ordering is the canonical way to prevent cyclic wait deadlocks when multiple threads transfer between the same pair of accounts.

### 4. Load test framework

**Decision**: Use a manual `ExecutorService` (fixed thread pool) submitting `Callable` tasks via `invokeAll`. Collect `Future` results to compute per-scenario metrics. No JUnitPerf dependency added (not in pom, and its extra overhead is unnecessary for the metrics required).

**Why over JUnitPerf**: JUnitPerf adds a dependency and has its own report format. A manual pool gives direct access to per-task timing, attempt counts, and success/failure counts needed for the custom Markdown report.

### 5. Package layout (hexagonal)

```
ua.telesens.o320.ai.t01
├── domain
│   ├── model          — Balance, Transaction, BalanceHist (@Entity)
│   └── port           — TransactionServicePort (application port interface)
├── application        — TransactionServiceImpl
└── infrastructure
    ├── adapter.web    — TransactionController (implements TransactionApi)
    └── persistence    — JPA repositories + BalanceRepositoryFactory
```

### 6. Transaction boundary

The entire transfer (read both balances → update → insert Transaction + 2× BalanceHist) executes inside a single `@Transactional` method. The `delayInMillis` sleep happens inside the transaction to simulate contention, exactly as specified.

## Risks / Trade-offs

| Risk | Mitigation |
|---|---|
| Optimistic lock retries under high concurrency may starve some threads | `retryCount=100` in tests; test scenario verifies final `totalBalance == 0` |
| Deadlock still possible with pessimistic lock if ordering not respected | Lock-order enforcement is unconditional and covered by multi-thread test |
| H2 in-memory DB in `@DataJpaTest` does not support `SELECT … FOR UPDATE` semantics fully | Load tests use TestContainers MySQL; `@DataJpaTest` unit tests use optimistic path only |
| Spring Boot 4.0.2 may have API differences from 3.x docs | Use Spring Boot 4 BOM; avoid deprecated APIs; verify at compile time |
| Report file written to `target/` — lost on `mvn clean` | Acceptable for educational context; document in test output path |

## Migration Plan

This is a greenfield application. Steps:
1. Implement domain entities and JPA repositories
2. Implement service and controller
3. Run `mvn generate-sources` to verify generated API compiles with controller
4. Implement load tests; run `mvn verify` with TestContainers (requires Docker)
5. Review generated Markdown report in `target/load-test-report/`

No rollback strategy needed (no existing production system).

## Open Questions

1. Should `delayInMillis` sleep occur before or after both balance reads? The spec says "if `delayInMillis > 0` then sleep" — assumed to be between reads and write to maximize contention window.
Answers: between reads and write to maximize contention window
2. Should `clean` operation reset MySQL auto-increment sequences for `TRANS_ID` etc.? Not specified — implement as `DELETE FROM` without resetting sequence (IDs will grow across test runs).
Answer: use truncate table (faster than delete)
3. Report file location: `target/load-test-report/report.md`? Or printed to test stdout? — Assumed file output so it survives test run review.
Answer: file output 

