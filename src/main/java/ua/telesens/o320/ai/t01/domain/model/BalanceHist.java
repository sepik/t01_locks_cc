package ua.telesens.o320.ai.t01.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "BALANCE_HIST")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BalanceHist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "HIST_ID")
    private Long histId;

    @Column(name = "TRANS_ID", nullable = false)
    private Long transId;

    @Column(name = "ACCOUNT_ID", nullable = false)
    private Long accountId;

    @Column(name = "BALANCE_BEFORE", nullable = false, precision = 11, scale = 2)
    private BigDecimal balanceBefore;

    @Column(name = "BALANCE_AFTER", nullable = false, precision = 11, scale = 2)
    private BigDecimal balanceAfter;
}
