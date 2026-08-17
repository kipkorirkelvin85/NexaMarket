package com.example.backend.shipping;

import com.example.backend.catalog.common.FulfillmentType;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "shipping_rates", uniqueConstraints = @UniqueConstraint(name = "uk_shipping_rate_zone_fulfillment", columnNames = {"zone_id", "fulfillment_type"}))
@Getter @Setter @NoArgsConstructor
public class ShippingRate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "zone_id", nullable = false) private ShippingZone zone;
    @Enumerated(EnumType.STRING) @Column(name = "fulfillment_type", nullable = false, length = 40) private FulfillmentType fulfillmentType;
    @Column(name = "base_fee", nullable = false, precision = 19, scale = 2) private BigDecimal baseFee;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false) private Instant updatedAt;
}
