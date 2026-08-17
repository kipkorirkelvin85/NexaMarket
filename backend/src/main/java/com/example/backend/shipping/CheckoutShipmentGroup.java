package com.example.backend.shipping;

import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.checkout.CheckoutSession;
import com.example.backend.profile.seller.SellerProfile;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "checkout_shipment_groups")
@Getter @Setter @NoArgsConstructor
public class CheckoutShipmentGroup {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "checkout_session_id", nullable = false) private CheckoutSession checkoutSession;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "seller_id", nullable = false) private SellerProfile seller;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "shipping_zone_id") private ShippingZone shippingZone;
    @Column(name = "seller_name", nullable = false, length = 180) private String sellerName;
    @Enumerated(EnumType.STRING) @Column(name = "fulfillment_type", nullable = false, length = 40) private FulfillmentType fulfillmentType;
    @Column(name = "shipping_amount", nullable = false, precision = 19, scale = 2) private BigDecimal shippingAmount;
    @Column(name = "item_count", nullable = false) private int itemCount;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
}
