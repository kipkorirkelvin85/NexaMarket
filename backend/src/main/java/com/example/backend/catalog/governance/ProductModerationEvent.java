package com.example.backend.catalog.governance;

import com.example.backend.catalog.product.Product;
import com.example.backend.catalog.product.ProductStatus;
import com.example.backend.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "product_moderation_events")
@Getter @Setter @NoArgsConstructor
public class ProductModerationEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id") private Product product;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "admin_user_id") private User adminUser;
    @Column(nullable = false, length = 40) private String action;
    @Enumerated(EnumType.STRING) @Column(name = "previous_status", nullable = false, length = 30) private ProductStatus previousStatus;
    @Enumerated(EnumType.STRING) @Column(name = "new_status", nullable = false, length = 30) private ProductStatus newStatus;
    @Enumerated(EnumType.STRING) @Column(name = "reason_code", length = 80) private ProductModerationReason reasonCode;
    @Column(name = "admin_note", columnDefinition = "TEXT") private String adminNote;
    @Column(name = "created_at", insertable = false, updatable = false) private Instant createdAt;
}
