---
## Scenario: threads=1 | transactions=1000 | accounts=5 | delay=0ms | retry=100 | lock=OPTIMISTIC
_Generated: 2026-03-17T17:14:12.4209503_

| Metric | Value |
|--------|-------|
| Successful transactions | 1000 / 1000 |
| Total duration | 26922 ms |
| Avg transaction duration | 26,9 ms |
| Avg attempts (successful) | 1,00 |
| Max attempts (successful) | 1 |
| Final total balance | 0.00 |
| Balance integrity | **PASS** |

---
## Scenario: threads=1 | transactions=1000 | accounts=5 | delay=0ms | retry=100 | lock=PESSIMISTIC
_Generated: 2026-03-17T17:14:50.7284216_

| Metric | Value |
|--------|-------|
| Successful transactions | 1000 / 1000 |
| Total duration | 21718 ms |
| Avg transaction duration | 21,7 ms |
| Avg attempts (successful) | 1,00 |
| Max attempts (successful) | 1 |
| Final total balance | 0.00 |
| Balance integrity | **PASS** |

---
## Scenario: threads=5 | transactions=1000 | accounts=5 | delay=0ms | retry=100 | lock=OPTIMISTIC
_Generated: 2026-03-17T17:15:18.8401543_

| Metric | Value |
|--------|-------|
| Successful transactions | 1000 / 1000 |
| Total duration | 27746 ms |
| Avg transaction duration | 137,8 ms |
| Avg attempts (successful) | 4,21 |
| Max attempts (successful) | 51 |
| Final total balance | 0.00 |
| Balance integrity | **PASS** |

---
## Scenario: threads=5 | transactions=1000 | accounts=5 | delay=0ms | retry=100 | lock=PESSIMISTIC
_Generated: 2026-03-17T17:15:32.2819122_

| Metric | Value |
|--------|-------|
| Successful transactions | 1000 / 1000 |
| Total duration | 12679 ms |
| Avg transaction duration | 63,3 ms |
| Avg attempts (successful) | 1,00 |
| Max attempts (successful) | 1 |
| Final total balance | 0.00 |
| Balance integrity | **PASS** |

