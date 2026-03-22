package ua.telesens.o320.ai.t01.loadtest;

import java.math.BigDecimal;
import java.util.List;

public record LoadTestResult(
        int successCount,
        long totalDurationMs,
        List<TaskResult> taskResults,
        BigDecimal totalBalance,
        long transactionCount
) {
    public double avgDurationMs() {
        return taskResults.stream().mapToLong(TaskResult::durationMs).average().orElse(0);
    }

    public double avgAttempts() {
        return taskResults.stream()
                .filter(TaskResult::success)
                .mapToInt(TaskResult::attempts)
                .average()
                .orElse(0);
    }

    public int maxAttempts() {
        return taskResults.stream()
                .filter(TaskResult::success)
                .mapToInt(TaskResult::attempts)
                .max()
                .orElse(0);
    }
}
