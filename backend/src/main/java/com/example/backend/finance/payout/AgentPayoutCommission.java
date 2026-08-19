package com.example.backend.finance.payout;

import com.example.backend.finance.commission.AgentCommission;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "agent_payout_commissions", uniqueConstraints = @UniqueConstraint(name = "uk_agent_payout_commission", columnNames = {"payout_id", "commission_id"}))
@Getter @Setter @NoArgsConstructor
public class AgentPayoutCommission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "payout_id", nullable = false) private AgentPayout payout;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "commission_id", nullable = false) private AgentCommission commission;
    @Column(name = "allocated_amount", nullable = false, precision = 19, scale = 2) private BigDecimal allocatedAmount;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
}
