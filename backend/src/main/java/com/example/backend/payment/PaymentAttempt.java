package com.example.backend.payment;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(
        name = "payment_attempts",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_payment_attempts_idempotency", columnNames = "idempotency_key"),
                @UniqueConstraint(name = "uk_payment_attempts_number", columnNames = {"payment_id", "attempt_number"})
        }
)
@Getter @Setter @NoArgsConstructor
public class PaymentAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "payment_id", nullable = false) private Payment payment;
    @Column(name = "attempt_number", nullable = false) private int attemptNumber;
    @Column(name = "idempotency_key", nullable = false, length = 120) private String idempotencyKey;
    @Enumerated(EnumType.STRING) @Column(name = "provider", nullable = false, length = 40) private PaymentProvider provider;
    @Enumerated(EnumType.STRING) @Column(name = "method", nullable = false, length = 30) private PaymentMethod method;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 30) private PaymentAttemptStatus status = PaymentAttemptStatus.CREATED;
    @Column(name = "provider_reference", length = 160) private String providerReference;
    @Column(name = "merchant_request_id", length = 120) private String merchantRequestId;
    @Column(name = "checkout_request_id", length = 160) private String checkoutRequestId;
    @Column(name = "failure_code", length = 80) private String failureCode;
    @Column(name = "failure_message", length = 500) private String failureMessage;
    @Column(name = "initiated_at", nullable = false) private Instant initiatedAt;
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false) private Instant updatedAt;
}
