# T01 Locks — Optimistic vs Pessimistic Locking

Spring Boot application demonstrating and benchmarking **optimistic** (`@Version`) and **pessimistic** (`SELECT … FOR UPDATE`) database locking strategies using Spring Data JPA / Hibernate and MySQL.

---

## Tech Stack

| Layer        | Technology                                     |
|--------------|------------------------------------------------|
| Runtime      | Java 25                                        |
| Framework    | Spring Boot 4.0.2                              |
| Persistence  | Spring Data JPA, Hibernate, MySQL              |
| API codegen  | OpenAPI Generator (TypeSpec → OpenAPI → Java)  |
| Mapping      | MapStruct + Lombok                             |
| Tests        | JUnit 5, Testcontainers (MySQL)                |
| Infra        | Docker / docker-compose                        |

---

## Database Schema

Schema DDL: [`database/ddl.sql`](database/ddl.sql)

### ER Diagram

![ER Diagram](docs/er_diagram.png)

### Tables

| Table          | Purpose                                                    |
|----------------|------------------------------------------------------------|
| `BALANCE`      | Account balance; `VERSION` column used for optimistic lock |
| `TRANSACTION`  | Fund-transfer record between two accounts                  |
| `BALANCE_HIST` | Before/after snapshot for each account per transaction     |

---

## API

Full TypeSpec specification: [`src/main/resources/api/transaction.tsp`](src/main/resources/api/transaction.tsp)

Base path: `/transaction`

### Endpoints

#### `POST /transaction` — Create transaction

Transfers `amount` from `accountId1` to `accountId2`.
Locks balances in ascending `accountId` order to prevent deadlocks.

**Request body**

| Field          | Type        | Constraints        | Description                                     |
|----------------|-------------|--------------------|-------------------------------------------------|
| `accountId1`   | `int64`     | required           | Source account                                  |
| `accountId2`   | `int64`     | required, ≠ acct1  | Destination account                             |
| `amount`       | `decimal`   | ≥ 0.01             | Transfer amount                                 |
| `delayInMillis`| `int64`     | ≥ 0                | Artificial delay between reads and write (ms)   |
| `retryCount`   | `int32`     | ≥ 0                | Max retry attempts on transient failure (0 = none) |
| `lock`         | `LockType`  | OPTIMISTIC \| PESSIMISTIC | Locking strategy                       |

**Responses**

| Status | Body                        | Meaning                          |
|--------|-----------------------------|----------------------------------|
| `201`  | `{ tranId, attempts }`      | Transaction created successfully |
| `400`  | `ErrorResponse`             | Validation error                 |
| `422`  | `ErrorResponse`             | Business rule violation          |
| `500`  | `ErrorResponse`             | Internal server error            |

---

#### `POST /transaction/clean` — Initialize system

Truncates all tables and creates N accounts with zero balance.

**Request body**

| Field      | Type    | Description                          |
|------------|---------|--------------------------------------|
| `accounts` | `int32` | Number of accounts to create (IDs 1…N) |

**Responses:** `204 No Content` on success, `500` on error.

---

#### `GET /transaction/summary` — Get summary

Returns the total balance across all accounts and the number of processed transactions.

**Response body**

| Field              | Type      | Description                  |
|--------------------|-----------|------------------------------|
| `totalBalance`     | `decimal` | Sum of all account balances  |
| `transactionCount` | `int64`   | Total number of transactions |

**Responses:** `200` on success, `500` on error.

---

## Locking Strategies

### Optimistic (`LockType.OPTIMISTIC`)
- Uses Hibernate `@Version` on `BALANCE`.
- No DB-level lock held during the read phase.
- On commit, Hibernate issues `UPDATE … WHERE id=? AND version=?`; a mismatch throws `OptimisticLockException` and triggers a retry.
- Best for **low-contention, read-heavy** workloads.

### Pessimistic (`LockType.PESSIMISTIC`)
- Issues `SELECT … FOR UPDATE` when loading each `BALANCE` row.
- Competing threads queue at the DB level — no retries needed.
- Locks acquired in **ascending `accountId` order** to prevent deadlocks.
- Best for **high-contention, write-heavy** workloads.

---

### Build & run
```bash
./mvnw spring-boot:run
```

---

## Load Tests

Tests use Testcontainers (spins up a real MySQL container) and cover 4 scenarios:

| # | Threads | Lock        | Transactions | Accounts | Delay | Max retries |
|---|---------|-------------|--------------|----------|-------|-------------|
| 1 | 1       | OPTIMISTIC  | 1 000        | 5        | 0 ms  | 100         |
| 2 | 1       | PESSIMISTIC | 1 000        | 5        | 0 ms  | 100         |
| 3 | 5       | OPTIMISTIC  | 1 000        | 5        | 0 ms  | 100         |
| 4 | 5       | PESSIMISTIC | 1 000        | 5        | 0 ms  | 100         |

Run tests:
```bash
./mvnw test
```

---

## Results & Analysis

| Document | Description |
|----------|-------------|
| [report/report.md](report/report.md) | Raw metrics for each scenario |
| [report/analysis.md](report/analysis.md) | Charts and comparative analysis |

### Key findings

| Scenario     | Total duration | Avg tx duration | Avg attempts | Throughput  |
|--------------|---------------|-----------------|--------------|-------------|
| T=1 OPTIMISTIC  | 26 922 ms  | 26.9 ms         | 1.00         | 37.2 tx/s   |
| T=1 PESSIMISTIC | 21 718 ms  | 21.7 ms         | 1.00         | 46.0 tx/s   |
| T=5 OPTIMISTIC  | 27 746 ms  | 137.8 ms        | 4.21 (max 51)| 36.0 tx/s   |
| T=5 PESSIMISTIC | **12 679 ms**  | **63.3 ms**  | **1.00**     | **78.9 tx/s** |

All scenarios passed the balance-integrity check (total balance = 0.00).

**Pessimistic locking wins** under concurrency:
- **2.2× higher throughput** with 5 threads (78.9 vs 36.0 tx/s).
- **2.2× lower average latency** (63.3 vs 137.8 ms).
- No retry amplification — optimistic locking averaged 4.21 retries per transaction with a maximum of 51.

See the [full analysis](report/analysis.md) for charts and recommendations.
