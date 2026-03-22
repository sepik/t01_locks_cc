package ua.telesens.o320.ai.t01.loadtest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;

/**
 * Orchestrates a single load-test scenario:
 * 1. clean — reset state
 * 2. load — submit N transactions via thread pool
 * 3. verify — call summary and return results
 */
public class LoadTestRunner {

    private final String baseUrl;
    private final RestTemplate restTemplate;
    private final int threads;
    private final int transactions;
    private final int accounts;
    private final long delayInMillis;
    private final int retryCount;
    private final LockType lockType;

    public LoadTestRunner(String baseUrl, RestTemplate restTemplate,
                          int threads, int transactions, int accounts,
                          long delayInMillis, int retryCount, LockType lockType) {
        this.baseUrl = baseUrl;
        this.restTemplate = restTemplate;
        this.threads = threads;
        this.transactions = transactions;
        this.accounts = accounts;
        this.delayInMillis = delayInMillis;
        this.retryCount = retryCount;
        this.lockType = lockType;
    }

    public LoadTestResult run() throws InterruptedException {
        // Phase 1: clean
        restTemplate.postForEntity(
                baseUrl + "/transaction/clean",
                new CleanRequest().accounts(accounts),
                Void.class);

        // Phase 2: load
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Callable<TaskResult>> tasks = buildTasks();

        long start = System.currentTimeMillis();
        List<Future<TaskResult>> futures = pool.invokeAll(tasks);
        pool.shutdown();
        long totalDuration = System.currentTimeMillis() - start;

        List<TaskResult> results = collectResults(futures);
        int successCount = (int) results.stream().filter(TaskResult::success).count();

        // Phase 3: verify
        ResponseEntity<TransactionSummary> summaryResp = restTemplate.getForEntity(
                baseUrl + "/transaction/summary", TransactionSummary.class);
        BigDecimal totalBalance = summaryResp.getBody() != null
                ? summaryResp.getBody().getTotalBalance()
                : BigDecimal.valueOf(Long.MAX_VALUE);
        long txCount = summaryResp.getBody() != null
                ? summaryResp.getBody().getTransactionCount()
                : -1;

        return new LoadTestResult(successCount, totalDuration, results, totalBalance, txCount);
    }

    private List<Callable<TaskResult>> buildTasks() {
        Random rnd = new Random();
        List<Callable<TaskResult>> tasks = new ArrayList<>(transactions);
        for (int i = 0; i < transactions; i++) {
            tasks.add(() -> {
                long[] pair = randomPair(rnd, accounts);
                CreateTransactionRequest req = new CreateTransactionRequest(
                        pair[0], pair[1], BigDecimal.valueOf(1000),
                        delayInMillis, retryCount, lockType);
                long t0 = System.currentTimeMillis();
                try {
                    ResponseEntity<CreateTransactionResponse> resp = restTemplate.postForEntity(
                            baseUrl + "/transaction", req, CreateTransactionResponse.class);
                    long dur = System.currentTimeMillis() - t0;
                    boolean ok = resp.getStatusCode() == HttpStatus.CREATED && resp.getBody() != null;
                    int att = ok ? resp.getBody().getAttempts() : 0;
                    return new TaskResult(ok, dur, att);
                } catch (Exception e) {
                    return new TaskResult(false, System.currentTimeMillis() - t0, 0);
                }
            });
        }
        return tasks;
    }

    private static long[] randomPair(Random rnd, int accounts) {
        long a = rnd.nextInt(accounts) + 1;
        long b;
        do {
            b = rnd.nextInt(accounts) + 1;
        } while (b == a);
        return new long[]{a, b};
    }

    private static List<TaskResult> collectResults(List<Future<TaskResult>> futures) {
        List<TaskResult> results = new ArrayList<>(futures.size());
        for (Future<TaskResult> f : futures) {
            try {
                results.add(f.get());
            } catch (Exception e) {
                results.add(new TaskResult(false, 0, 0));
            }
        }
        return results;
    }
}
