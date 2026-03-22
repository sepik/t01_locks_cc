package ua.telesens.o320.ai.t01.loadtest;

import org.apache.commons.io.FileUtils;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.LockType;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MarkdownReportWriter {

    private static final Path REPORT_PATH =
            Paths.get("target", "load-test-report", "report.md");

    public void append(ScenarioParams params, LoadTestResult result) {
        String section = buildSection(params, result);
        try {
            Files.createDirectories(REPORT_PATH.getParent());
            Files.writeString(REPORT_PATH, section,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String buildSection(ScenarioParams p, LoadTestResult r) {
        String integrity = r.totalBalance() != null &&
                r.totalBalance().compareTo(java.math.BigDecimal.ZERO) == 0 ? "PASS" : "FAIL";
        return """
                ---
                ## Scenario: threads=%d | transactions=%d | accounts=%d | delay=%dms | retry=%d | lock=%s
                _Generated: %s_

                | Metric | Value |
                |--------|-------|
                | Successful transactions | %d / %d |
                | Total duration | %d ms |
                | Avg transaction duration | %.1f ms |
                | Avg attempts (successful) | %.2f |
                | Max attempts (successful) | %d |
                | Final total balance | %s |
                | Balance integrity | **%s** |

                """.formatted(
                p.threads(), p.transactions(), p.accounts(), p.delayInMillis(), p.retryCount(), p.lockType(),
                LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                r.successCount(), p.transactions(),
                r.totalDurationMs(),
                r.avgDurationMs(),
                r.avgAttempts(),
                r.maxAttempts(),
                r.totalBalance(),
                integrity
        );
    }

    public record ScenarioParams(int threads, int transactions, int accounts,
                                 long delayInMillis, int retryCount, LockType lockType) {
    }
}
