package com.example.backend.refund;

import com.example.backend.finance.engine.FinancialSnapshot;
import com.example.backend.order.SellerOrder;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "refund_seller_allocations", uniqueConstraints = @UniqueConstraint(name = "uk_refund_allocation_request_seller", columnNames = {"refund_request_id", "seller_order_id"}))
@Getter @Setter @NoArgsConstructor
public class RefundSellerAllocation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "refund_request_id", nullable = false) private RefundRequest refundRequest;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "seller_order_id", nullable = false) private SellerOrder sellerOrder;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "financial_snapshot_id", nullable = false) private FinancialSnapshot financialSnapshot;
    @Column(name = "amount", nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(name = "currency", nullable = false, length = 8) private String currency = "KES";
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
}
