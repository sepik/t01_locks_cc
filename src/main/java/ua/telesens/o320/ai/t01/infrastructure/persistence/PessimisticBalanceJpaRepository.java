package ua.telesens.o320.ai.t01.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ua.telesens.o320.ai.t01.domain.model.Balance;

import java.util.Optional;

@Repository
public interface PessimisticBalanceJpaRepository extends JpaRepository<Balance, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Balance b WHERE b.accountId = :id")
    Optional<Balance> findByIdForUpdate(@Param("id") Long id);
}
