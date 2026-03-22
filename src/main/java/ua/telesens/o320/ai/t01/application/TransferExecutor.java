package ua.telesens.o320.ai.t01.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ua.telesens.o320.ai.t01.domain.model.Balance;
import ua.telesens.o320.ai.t01.domain.model.BalanceHist;
import ua.telesens.o320.ai.t01.domain.model.Transaction;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.CreateTransactionRequest;
import ua.telesens.o320.ai.t01.infrastructure.persistence.BalanceHistJpaRepository;
import ua.telesens.o320.ai.t01.infrastructure.persistence.BalanceRepositoryFactory;
import ua.telesens.o320.ai.t01.infrastructure.persistence.TransactionJpaRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Executes a single fund transfer attempt inside a REQUIRES_NEW transaction.
 * Separate bean is required so that Spring AOP proxy applies @Transactional
 * on retries (each retry gets a fresh transaction).
 */
@Component
@RequiredArgsConstructor
public class TransferExecutor {

    private final BalanceRepositoryFactory balanceFactory;
    private final TransactionJpaRepository transactionRepo;
    private final BalanceHistJpaRepository balanceHistRepo;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long execute(CreateTransactionRequest req) {
        long loId = Math.min(req.getAccountId1(), req.getAccountId2());
        long hiId = Math.max(req.getAccountId1(), req.getAccountId2());

        // Lock in consistent order to prevent deadlocks
        Balance loBalance = balanceFactory.findById(req.getLock(), loId)
                .orElseThrow(() -> new BusinessException("Account not found: " + loId));
        Balance hiBalance = balanceFactory.findById(req.getLock(), hiId)
                .orElseThrow(() -> new BusinessException("Account not found: " + hiId));

        // Sleep between reads and write to maximize contention window
        if (req.getDelayInMillis() > 0) {
            try {
                Thread.sleep(req.getDelayInMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        Balance account1 = req.getAccountId1() == loId ? loBalance : hiBalance;
        Balance account2 = req.getAccountId1() == loId ? hiBalance : loBalance;

        BigDecimal balBefore1 = account1.getBalance();
        BigDecimal balBefore2 = account2.getBalance();

        account1.setBalance(account1.getBalance().subtract(req.getAmount()));
        account2.setBalance(account2.getBalance().add(req.getAmount()));

        Transaction tx = transactionRepo.save(Transaction.builder()
                .account1Id(req.getAccountId1())
                .account2Id(req.getAccountId2())
                .transDt(LocalDateTime.now())
                .amount(req.getAmount())
                .build());

        balanceHistRepo.save(BalanceHist.builder()
                .transId(tx.getTransId())
                .accountId(req.getAccountId1())
                .balanceBefore(balBefore1)
                .balanceAfter(account1.getBalance())
                .build());

        balanceHistRepo.save(BalanceHist.builder()
                .transId(tx.getTransId())
                .accountId(req.getAccountId2())
                .balanceBefore(balBefore2)
                .balanceAfter(account2.getBalance())
                .build());

        return tx.getTransId();
    }
}
