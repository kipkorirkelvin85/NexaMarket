package com.example.backend.refund;

import com.example.backend.order.MarketplaceOrder;
import com.example.backend.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "refund_requests", uniqueConstraints = @UniqueConstraint(name = "uk_refund_requests_number", columnNames = "request_number"))
@Getter @Setter @NoArgsConstructor
public class RefundRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private MarketplaceOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "buyer_user_id", nullable = false) private User buyer;
    @Column(name = "request_number", nullable = false, length = 50, unique = true) private String requestNumber;
    @Enumerated(EnumType.STRING) @Column(name = "type", nullable = false, length = 30) private RefundRequestType type = RefundRequestType.REFUND;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 30) private RefundRequestStatus status = RefundRequestStatus.REQUESTED;
    @Enumerated(EnumType.STRING) @Column(name = "reason_code", nullable = false, length = 50) private RefundReasonCode reasonCode;
    @Column(name = "reason_details", length = 1000) private String reasonDetails;
    @Column(name = "requested_amount", nullable = false, precision = 19, scale = 2) private BigDecimal requestedAmount;
    @Column(name = "approved_amount", precision = 19, scale = 2) private BigDecimal approvedAmount;
    @Column(name = "currency", nullable = false, length = 8) private String currency = "KES";
    @Column(name = "admin_note", length = 1000) private String adminNote;
    @Column(name = "provider", length = 60) private String provider;
    @Column(name = "provider_reference", length = 160) private String providerReference;
    @Column(name = "requested_at", nullable = false) private Instant requestedAt;
    @Column(name = "reviewed_at") private Instant reviewedAt;
    @Column(name = "approved_at") private Instant approvedAt;
    @Column(name = "rejected_at") private Instant rejectedAt;
    @Column(name = "processing_at") private Instant processingAt;
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "cancelled_at") private Instant cancelledAt;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false) private Instant updatedAt;
}
