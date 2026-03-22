package ua.telesens.o320.ai.t01.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.telesens.o320.ai.t01.domain.model.Balance;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.LockType;

import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BalanceRepositoryFactoryTest {

    @Mock
    private BalanceJpaRepository optimistic;
    @Mock
    private PessimisticBalanceJpaRepository pessimistic;

    @InjectMocks
    private BalanceRepositoryFactory factory;

    @Test
    void findById_with_optimistic_lock_calls_optimistic_repo() {
        when(optimistic.findByIdOptimistic(1L)).thenReturn(Optional.of(new Balance()));

        factory.findById(LockType.OPTIMISTIC, 1L);

        verify(optimistic).findByIdOptimistic(1L);
        verifyNoInteractions(pessimistic);
    }

    @Test
    void findById_with_pessimistic_lock_calls_pessimistic_repo() {
        when(pessimistic.findByIdForUpdate(2L)).thenReturn(Optional.of(new Balance()));

        factory.findById(LockType.PESSIMISTIC, 2L);

        verify(pessimistic).findByIdForUpdate(2L);
        verifyNoInteractions(optimistic);
    }
}
