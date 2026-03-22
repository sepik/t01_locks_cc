package ua.telesens.o320.ai.t01.infrastructure.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ua.telesens.o320.ai.t01.domain.model.Balance;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.LockType;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BalanceRepositoryFactory {

    private final BalanceJpaRepository optimistic;
    private final PessimisticBalanceJpaRepository pessimistic;

    public Optional<Balance> findById(LockType lockType, Long id) {
        return lockType == LockType.PESSIMISTIC
                ? pessimistic.findByIdForUpdate(id)
                : optimistic.findByIdOptimistic(id);
    }
}
