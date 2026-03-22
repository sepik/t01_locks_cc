package ua.telesens.o320.ai.t01.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ua.telesens.o320.ai.t01.domain.model.Balance;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface BalanceJpaRepository extends JpaRepository<Balance, Long> {

    @Lock(LockModeType.OPTIMISTIC)
    @Query("SELECT b FROM Balance b WHERE b.accountId = :id")
    Optional<Balance> findByIdOptimistic(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(b.balance), 0) FROM Balance b")
    BigDecimal sumAllBalances();
}
