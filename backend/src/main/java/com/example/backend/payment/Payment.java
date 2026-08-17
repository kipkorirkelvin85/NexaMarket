package com.example.backend.payment;

import com.example.backend.order.MarketplaceOrder;
import com.example.backend.user.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_payments_order", columnNames = "order_id"),
                @UniqueConstraint(name = "uk_payments_reference", columnNames = "payment_reference")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false, unique = true) private MarketplaceOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "buyer_user_id", nullable = false) private User buyer;
    @Column(name = "payment_reference", nullable = false, length = 50, unique = true) private String paymentReference;
    @Enumerated(EnumType.STRING) @Column(name = "method", nullable = false, length = 30) private PaymentMethod method;
    @Enumerated(EnumType.STRING) @Column(name = "provider", nullable = false, length = 40) private PaymentProvider provider = PaymentProvider.MANUAL_TEST;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 30) private PaymentStatus status = PaymentStatus.PENDING;
    @Column(name = "amount", nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(name = "currency", nullable = false, length = 3) private String currency = "KES";
    @Column(name = "paid_at") private Instant paidAt;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false) private Instant updatedAt;
}
