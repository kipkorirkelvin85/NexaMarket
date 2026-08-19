package com.example.backend.finance.commission;

import com.example.backend.finance.engine.FinancialSnapshot;
import com.example.backend.order.MarketplaceOrder;
import com.example.backend.order.SellerOrder;
import com.example.backend.profile.agent.AgentProfile;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "agent_commissions")
@Getter
@Setter
@NoArgsConstructor
public class AgentCommission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private AgentProfile agent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_order_id", nullable = false)
    private SellerOrder sellerOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financial_snapshot_id", nullable = false)
    private FinancialSnapshot financialSnapshot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marketplace_order_id", nullable = false)
    private MarketplaceOrder marketplaceOrder;

    @Column(name = "agent_code_snapshot", nullable = false, length = 64)
    private String agentCodeSnapshot;

    @Column(name = "referral_code_snapshot", length = 32)
    private String referralCodeSnapshot;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 8)
    private String currency = "KES";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AgentCommissionStatus status = AgentCommissionStatus.PENDING;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "available_at")
    private Instant availableAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "reversed_at")
    private Instant reversedAt;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;
}
