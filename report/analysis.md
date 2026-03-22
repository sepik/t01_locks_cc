# Load-Test Analysis — Optimistic vs Pessimistic Locking

**Project:** `t01_locks` — Spring Boot / Spring Data JPA / Hibernate / MySQL
**Date:** 2026-03-17
**Transactions per scenario:** 1 000 | **Accounts:** 5 | **Delay:** 0 ms | **Max retries:** 100

---

## 1. Test Scenarios & Raw Results

| # | Threads | Lock        | Success      | Total duration | Avg tx duration | Avg attempts | Max attempts | Balance |
|---|---------|-------------|--------------|----------------|-----------------|--------------|--------------|---------|
| 1 | 1       | OPTIMISTIC  | 1 000 / 1 000 | 26 922 ms      | 26.9 ms          | 1.00         | 1            | 0.00 ✅  |
| 2 | 1       | PESSIMISTIC | 1 000 / 1 000 | 21 718 ms      | 21.7 ms          | 1.00         | 1            | 0.00 ✅  |
| 3 | 5       | OPTIMISTIC  | 1 000 / 1 000 | 27 746 ms      | 137.8 ms         | 4.21         | 51           | 0.00 ✅  |
| 4 | 5       | PESSIMISTIC | 1 000 / 1 000 | 12 679 ms      | 63.3 ms          | 1.00         | 1            | 0.00 ✅  |

**All scenarios passed balance-integrity check** (sum of all account balances = 0.00 after all transfers).

---

## 2. Charts

### 2.1 Total Test Duration
![Total test duration](chart1_total_duration.png)

### 2.2 Average Transaction Duration
![Average transaction duration](chart2_avg_duration.png)

### 2.3 Retry Attempts per Transaction
![Retry attempts](chart3_retry_attempts.png)

### 2.4 Throughput (transactions / second)
![Throughput](chart4_throughput.png)

### 2.5 Head-to-Head Comparison
![Head-to-head comparison](chart5_comparison.png)

---

## 3. Analysis

### 3.1 Single-thread scenarios (no contention)

| Metric                  | OPTIMISTIC | PESSIMISTIC | Winner       |
|-------------------------|-----------|-------------|--------------|
| Total duration          | 26 922 ms | 21 718 ms   | Pessimistic  |
| Avg tx duration         | 26.9 ms   | 21.7 ms     | Pessimistic  |
| Avg attempts            | 1.00      | 1.00        | Tie          |
| Throughput              | 37.2 tx/s | 46.0 tx/s   | Pessimistic  |

With a single thread there is **zero contention**: neither lock type ever retries.
Pessimistic locking is **~19 % faster** in total wall-clock time.

The reason is overhead from Hibernate's version-column management (`@Version`):
- On each read, Hibernate must check that the version in the entity matches the row.
- On commit, an extra `UPDATE … WHERE id=? AND version=?` is issued instead of a plain `UPDATE`.
- Optimistic lock also typically forces a flush + version check even when no conflict exists.

In contrast, pessimistic locking (`SELECT … FOR UPDATE`) lets the DB engine serialize writes directly without extra round-trips per entity, leading to slightly lower per-transaction overhead in the no-contention case.

### 3.2 Multi-thread scenarios (high contention)

| Metric                  | OPTIMISTIC  | PESSIMISTIC | Winner       |
|-------------------------|------------|-------------|--------------|
| Total duration          | 27 746 ms  | 12 679 ms   | **Pessimistic** |
| Avg tx duration         | 137.8 ms   | 63.3 ms     | **Pessimistic** |
| Avg attempts            | 4.21       | 1.00        | **Pessimistic** |
| Max attempts            | 51         | 1           | **Pessimistic** |
| Throughput              | 36.0 tx/s  | **78.9 tx/s** | **Pessimistic** |
| Total duration vs T=1   | +3 %       | **−42 %**   | Pessimistic  |

With 5 threads competing over only 5 accounts, contention is very high.

**Optimistic locking under contention:**
- Threads detect conflict only at commit time; by then, work is already done and must be discarded.
- The average of **4.21 attempts** means each successful transaction cost ~4× the DB work on average.
- One transaction needed **51 attempts** — extreme tail latency under starvation.
- Despite retries, the system throughput (~36 tx/s) remained almost identical to the single-thread case because retry overhead consumed most of the parallelism gain.

**Pessimistic locking under contention:**
- Threads are serialized early (at `SELECT … FOR UPDATE`), so each waits but never redoes work.
- Every transaction succeeds in exactly **1 attempt** regardless of concurrency.
- The DB queue-based scheduling means 5 threads actually complete work ~2× faster than 1 thread (78.9 vs 46.0 tx/s), achieving **42 % shorter wall-clock time** compared to the single-thread pessimistic run.

### 3.3 Deadlock risk

The implementation acquires locks in a deterministic order: **lower `accountId` first, higher `accountId` second**. This canonical ordering eliminates circular-wait conditions and explains why **zero deadlocks** were recorded in any scenario despite highly concurrent access to the same 5 accounts.

### 3.4 Retry effectiveness

Retries (up to 100) are the safety net for optimistic-lock failures.
- With `retryCount=100` and 5 threads, all 1 000 transactions eventually succeeded.
- The maximum of 51 retries for a single transaction is a warning: under heavier concurrency or with `retryCount` set too low, transactions could exhaust retries and fail permanently.
- Pessimistic locking has no such risk: `retryCount` is irrelevant when `maxAttempts` stays at 1.

---

## 4. Summary

| Aspect                    | Optimistic                          | Pessimistic                            |
|---------------------------|-------------------------------------|----------------------------------------|
| **Low-contention perf**   | Slightly slower (version overhead)  | Slightly faster                        |
| **High-contention perf**  | Much slower (retry storm)           | Faster (queue-based serialization)     |
| **Retry count needed**    | Must be tuned carefully             | Not needed                             |
| **Deadlock risk**         | None (lock-free reads)              | Mitigated by ordered acquisition       |
| **Tail latency**          | High (max 51 retries)               | Low (max 1 attempt)                    |
| **Throughput scaling**    | Does not scale with threads         | Scales well with threads               |
| **Data integrity**        | Guaranteed (version mismatch abort) | Guaranteed (DB-level row lock)         |
| **Best use case**         | Low-contention, read-heavy workloads| High-contention, write-heavy workloads |

### Verdict

For this workload — **short-lived account-balance transfers with high account reuse across threads** — **pessimistic locking is the clear winner**:

- **2.2× higher throughput** under 5-thread concurrency (78.9 vs 36.0 tx/s)
- **2.2× lower average latency** under concurrency (63.3 vs 137.8 ms)
- **No retry amplification** — each unit of DB work is useful work

Optimistic locking would regain an advantage in scenarios where conflicts are rare (many accounts, low concurrency, or read-heavy access patterns), because it avoids holding row-level locks and allows higher read parallelism.

---

## 5. Recommendations

1. **Use pessimistic locking for financial transfer workloads** where account sets are small relative to concurrency.
2. **Tune `retryCount` conservatively** for optimistic locking; a value of 100 masked poor performance here — consider capping at 5–10 and failing fast to surface contention problems earlier.
3. **Monitor tail latency** (P99/max attempts) for optimistic lock deployments — the max of 51 retries indicates potential starvation under load spikes.
4. **Keep the ordered lock acquisition** (lower ID first) for pessimistic mode — it is essential for deadlock prevention and costs nothing.
5. **Add `delayInMillis > 0` scenarios** in future tests to measure how artificial latency (simulating slow external calls) amplifies the performance gap between the two strategies.
