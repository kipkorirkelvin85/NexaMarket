package com.example.backend.finance.settlement;

import com.example.backend.finance.engine.FinancialSnapshot;
import com.example.backend.order.SellerOrder;
import com.example.backend.profile.seller.SellerProfile;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "seller_settlements")
@Getter
@Setter
@NoArgsConstructor
public class SellerSettlement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financial_snapshot_id", nullable = false)
    private FinancialSnapshot financialSnapshot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_order_id", nullable = false)
    private SellerOrder sellerOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private SellerProfile seller;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 8)
    private String currency = "KES";

    @Column(name = "destination_type", nullable = false, length = 30)
    private String destinationType;

    @Column(name = "destination_reference", nullable = false, length = 160)
    private String destinationReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SellerSettlementStatus status = SellerSettlementStatus.REQUESTED;

    @Column(length = 60)
    private String provider;

    @Column(name = "provider_reference", length = 160)
    private String providerReference;

    @Column(name = "failure_code", length = 80)
    private String failureCode;

    @Column(name = "failure_message", length = 500)
    private String failureMessage;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "processing_at")
    private Instant processingAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "failed_at")
    private Instant failedAt;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;
}
