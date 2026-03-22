package ua.telesens.o320.ai.t01.application;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.CreateTransactionRequest;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.LockType;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.TransactionSummary;
import ua.telesens.o320.ai.t01.infrastructure.persistence.BalanceJpaRepository;
import ua.telesens.o320.ai.t01.infrastructure.persistence.TransactionJpaRepository;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private BalanceJpaRepository balanceRepo;
    @Mock
    private TransactionJpaRepository transactionRepo;
    @Mock
    private TransferExecutor transferExecutor;
    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private TransactionServiceImpl service;

    private CreateTransactionRequest request;

    @BeforeEach
    void setUp() {
        request = new CreateTransactionRequest(1L, 2L, BigDecimal.valueOf(100), 0L, 3, LockType.OPTIMISTIC);
    }

    @Test
    void create_success_on_first_attempt() {
        when(transferExecutor.execute(request)).thenReturn(42L);

        CreateResult result = service.create(request);

        assertThat(result.tranId()).isEqualTo(42L);
        assertThat(result.attempts()).isEqualTo(1);
        verify(transferExecutor, times(1)).execute(request);
    }

    @Test
    void create_retries_on_optimistic_lock_exception_and_succeeds() {
        when(transferExecutor.execute(request))
                .thenThrow(new ObjectOptimisticLockingFailureException("lock", null))
                .thenReturn(99L);

        CreateResult result = service.create(request);

        assertThat(result.tranId()).isEqualTo(99L);
        assertThat(result.attempts()).isEqualTo(2);
        verify(transferExecutor, times(2)).execute(request);
    }

    @Test
    void create_retries_on_deadlock_and_succeeds() {
        when(transferExecutor.execute(request))
                .thenThrow(new CannotAcquireLockException("deadlock"))
                .thenReturn(77L);

        CreateResult result = service.create(request);

        assertThat(result.tranId()).isEqualTo(77L);
        assertThat(result.attempts()).isEqualTo(2);
    }

    @Test
    void create_throws_after_all_retries_exhausted() {
        ObjectOptimisticLockingFailureException lockEx =
                new ObjectOptimisticLockingFailureException("lock", null);
        when(transferExecutor.execute(request)).thenThrow(lockEx);

        // retryCount=3 → maxAttempts=4 total attempts
        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        verify(transferExecutor, times(4)).execute(request);
    }

    @Test
    void create_throws_illegal_argument_when_same_account_ids() {
        CreateTransactionRequest sameAccounts =
                new CreateTransactionRequest(5L, 5L, BigDecimal.valueOf(100), 0L, 0, LockType.OPTIMISTIC);

        assertThatThrownBy(() -> service.create(sameAccounts))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("accountId1 must differ from accountId2");
        verifyNoInteractions(transferExecutor);
    }

    @Test
    void summary_returns_aggregated_values() {
        when(balanceRepo.sumAllBalances()).thenReturn(BigDecimal.valueOf(500));
        when(transactionRepo.count()).thenReturn(10L);

        TransactionSummary summary = service.summary();

        assertThat(summary.getTotalBalance()).isEqualByComparingTo("500");
        assertThat(summary.getTransactionCount()).isEqualTo(10L);
    }
}
