package ua.telesens.o320.ai.t01.application;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.telesens.o320.ai.t01.domain.model.Balance;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.CreateTransactionRequest;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.TransactionSummary;
import ua.telesens.o320.ai.t01.infrastructure.persistence.BalanceJpaRepository;
import ua.telesens.o320.ai.t01.infrastructure.persistence.TransactionJpaRepository;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionServicePort {

    private final BalanceJpaRepository balanceRepo;
    private final TransactionJpaRepository transactionRepo;
    private final TransferExecutor transferExecutor;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void clean(int accounts) {
        // TRUNCATE in FK-safe order; FK checks disabled to allow truncation while constraints exist.
        // Note: TRUNCATE is DDL and causes implicit commit in MySQL — this is intentional for clean.
        entityManager.createNativeQuery("SET FOREIGN_KEY_CHECKS = 0").executeUpdate();
        try {
            entityManager.createNativeQuery("TRUNCATE TABLE BALANCE_HIST").executeUpdate();
            entityManager.createNativeQuery("TRUNCATE TABLE `TRANSACTION`").executeUpdate();
            entityManager.createNativeQuery("TRUNCATE TABLE BALANCE").executeUpdate();
        } finally {
            entityManager.createNativeQuery("SET FOREIGN_KEY_CHECKS = 1").executeUpdate();
        }
        // Clear persistence context — TRUNCATE causes implicit commit, so JPA state must be reset
        entityManager.clear();

        // Insert N accounts with zero balance; auto_increment reset by TRUNCATE, so IDs start from 1
        for (int i = 0; i < accounts; i++) {
            balanceRepo.save(Balance.builder().balance(BigDecimal.ZERO).build());
        }
    }

    @Override
    public CreateResult create(CreateTransactionRequest request) {
        if (request.getAccountId1().equals(request.getAccountId2())) {
            throw new IllegalArgumentException("accountId1 must differ from accountId2");
        }
        int maxAttempts = request.getRetryCount() + 1;
        RuntimeException lastException = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                Long tranId = transferExecutor.execute(request);
                return new CreateResult(tranId, attempt);
            } catch (ObjectOptimisticLockingFailureException | CannotAcquireLockException e) {
                lastException = e;
            }
        }
        throw lastException;
    }

    @Override
    public TransactionSummary summary() {
        BigDecimal total = balanceRepo.sumAllBalances();
        long count = transactionRepo.count();
        return new TransactionSummary(total, count);
    }
}
