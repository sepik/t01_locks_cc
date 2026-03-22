package ua.telesens.o320.ai.t01.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "TRANSACTION")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TRANS_ID")
    private Long transId;

    @Column(name = "ACCOUNT1_ID", nullable = false)
    private Long account1Id;

    @Column(name = "ACCOUNT2_ID", nullable = false)
    private Long account2Id;

    @Column(name = "TRANS_DT", nullable = false)
    private LocalDateTime transDt;

    @Column(name = "AMOUNT", nullable = false, precision = 11, scale = 2)
    private BigDecimal amount;
}
