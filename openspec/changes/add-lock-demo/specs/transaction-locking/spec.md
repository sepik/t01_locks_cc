## ADDED Requirements

### Requirement: Balance entity supports optimistic locking via version field
The `BALANCE` table SHALL contain a `VERSION` column (bigint, default 0). The `Balance` JPA entity SHALL annotate this column with `@Version`. The persistence provider SHALL throw `OptimisticLockException` when a concurrent update detects a stale version.

#### Scenario: Concurrent optimistic update detected
- **WHEN** two transactions read the same `Balance` row simultaneously and both attempt to update it
- **THEN** the second flush SHALL throw `OptimisticLockException`

---

### Requirement: Balance entity supports pessimistic locking via SELECT FOR UPDATE
A separate repository implementation SHALL issue `SELECT … FOR UPDATE` when reading a `Balance` row to obtain a database-level exclusive row lock.

#### Scenario: Pessimistic lock blocks concurrent reader
- **WHEN** transaction A holds a pessimistic write lock on a `Balance` row
- **THEN** transaction B attempting to read the same row with `PESSIMISTIC_WRITE` SHALL block until A commits or rolls back

---

### Requirement: Clean operation resets system state
The `POST /transaction/clean` endpoint SHALL truncate `BALANCE_HIST`, `TRANSACTION`, and `BALANCE` tables (in FK-safe order), then insert `N` new `Balance` rows with `ACCOUNT_ID` 1..N and `BALANCE = 0`.

#### Scenario: Clean with N accounts
- **WHEN** `POST /transaction/clean` is called with `{ "accounts": 5 }`
- **THEN** the system SHALL respond `204 No Content`, and `SELECT COUNT(*) FROM BALANCE` SHALL return 5 with all balances equal to 0

#### Scenario: Clean is idempotent
- **WHEN** `POST /transaction/clean` is called twice with the same parameters
- **THEN** the second call SHALL also succeed with `204` and leave the system in the same initialized state

---

### Requirement: Create operation transfers funds atomically
The `POST /transaction` endpoint SHALL, within a single database transaction:
1. Lock the `Balance` row for `min(accountId1, accountId2)` first (deadlock prevention).
2. Lock the `Balance` row for `max(accountId1, accountId2)` second.
3. If `delayInMillis > 0`, sleep that many milliseconds (contention window between reads and write).
4. Debit `amount` from `accountId1` and credit `amount` to `accountId2`.
5. Insert one `TRANSACTION` record.
6. Insert two `BALANCE_HIST` records (one per account, storing balance before and after).

#### Scenario: Successful transfer with optimistic lock
- **WHEN** `POST /transaction` is called with valid `accountId1`, `accountId2`, `amount=1000`, `lock=OPTIMISTIC`, `delayInMillis=0`, `retryCount=0`
- **THEN** the system SHALL respond `201 Created` with a `tranId > 0` and `attempts=1`

#### Scenario: Successful transfer with pessimistic lock
- **WHEN** `POST /transaction` is called with `lock=PESSIMISTIC` and otherwise valid parameters
- **THEN** the system SHALL respond `201 Created` with a `tranId > 0` and `attempts >= 1`

#### Scenario: Delay is applied inside transaction
- **WHEN** `POST /transaction` is called with `delayInMillis=500`
- **THEN** response time SHALL be at least 500ms

#### Scenario: Unknown account rejected
- **WHEN** `POST /transaction` is called with an `accountId1` that does not exist in `BALANCE`
- **THEN** the system SHALL respond `422 Unprocessable Entity`

#### Scenario: Same account IDs rejected
- **WHEN** `accountId1 == accountId2`
- **THEN** the system SHALL respond `400 Bad Request`

---

### Requirement: Create operation retries on transient failures
When `retryCount > 0`, the service SHALL retry the transfer on `OptimisticLockException` or deadlock (`CannotAcquireLockException`) up to `retryCount` times. The response SHALL include the actual number of attempts made (1 = success on first try).

#### Scenario: Retry succeeds after optimistic conflict
- **WHEN** an optimistic lock conflict occurs on attempt 1 and succeeds on attempt 2, with `retryCount=5`
- **THEN** the system SHALL respond `201 Created` with `attempts=2`

#### Scenario: All retries exhausted
- **WHEN** every attempt results in a transient failure and `retryCount=3`
- **THEN** the system SHALL respond `500 Internal Server Error` after 3 failed attempts

---

### Requirement: Summary operation returns aggregate state
`GET /transaction/summary` SHALL return the sum of all `BALANCE.BALANCE` values and the count of rows in the `TRANSACTION` table.

#### Scenario: Summary after balanced transfers
- **WHEN** `clean(accounts=5)` is called, then N transfer transactions are created (all succeed)
- **THEN** `GET /transaction/summary` SHALL return `totalBalance=0` and `transactionCount=N`
