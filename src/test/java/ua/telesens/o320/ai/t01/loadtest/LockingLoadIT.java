package ua.telesens.o320.ai.t01.loadtest;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.LockType;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;


@TestMethodOrder(MethodOrderer.MethodName.class)
class LockingLoadIT extends LoadTestBase {

    private final MarkdownReportWriter reportWriter = new MarkdownReportWriter();

    @Test
    void scenario1_singleThread_optimistic() throws InterruptedException {
        runScenario(1, 1000, 5, 0, 100, LockType.OPTIMISTIC);
    }

    @Test
    void scenario2_singleThread_pessimistic() throws InterruptedException {
        runScenario(1, 1000, 5, 0, 100, LockType.PESSIMISTIC);
    }

    @Test
    void scenario3_multiThread_optimistic() throws InterruptedException {
        runScenario(5, 1000, 5, 0, 100, LockType.OPTIMISTIC);
    }

    @Test
    void scenario4_multiThread_pessimistic() throws InterruptedException {
        runScenario(5, 1000, 5, 0, 100, LockType.PESSIMISTIC);
    }

    private void runScenario(int threads, int transactions, int accounts,
                              long delayInMillis, int retryCount, LockType lockType)
            throws InterruptedException {
        LoadTestRunner runner = new LoadTestRunner(
                baseUrl, restTemplate,
                threads, transactions, accounts, delayInMillis, retryCount, lockType);

        LoadTestResult result = runner.run();

        MarkdownReportWriter.ScenarioParams params = new MarkdownReportWriter.ScenarioParams(
                threads, transactions, accounts, delayInMillis, retryCount, lockType);
        reportWriter.append(params, result);

        assertThat(result.totalBalance())
                .as("Total balance must be 0 after all transfers (balance integrity check)")
                .isEqualByComparingTo(BigDecimal.ZERO);
    }
}
