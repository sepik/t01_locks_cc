package ua.telesens.o320.ai.t01.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ua.telesens.o320.ai.t01.domain.model.BalanceHist;

@Repository
public interface BalanceHistJpaRepository extends JpaRepository<BalanceHist, Long> {
}
