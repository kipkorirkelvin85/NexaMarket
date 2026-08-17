package com.example.backend.order;

import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.profile.seller.SellerProfile;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="seller_orders")
@Getter @Setter @NoArgsConstructor
public class SellerOrder {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private MarketplaceOrder order;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seller_id",nullable=false) private SellerProfile seller;
    @Column(name="seller_name",nullable=false,length=180) private String sellerName;
    @Enumerated(EnumType.STRING) @Column(name="fulfillment_type",nullable=false,length=40) private FulfillmentType fulfillmentType;
    @Column(name="shipping_zone_code",length=80) private String shippingZoneCode;
    @Column(name="shipping_zone_name",length=160) private String shippingZoneName;
    @Column(name="item_subtotal",nullable=false,precision=19,scale=2) private BigDecimal itemSubtotal;
    @Column(name="agent_commission_amount",nullable=false,precision=19,scale=2) private BigDecimal agentCommissionAmount=BigDecimal.ZERO;
    @Column(name="platform_fee_amount",nullable=false,precision=19,scale=2) private BigDecimal platformFeeAmount=BigDecimal.ZERO;
    @Column(name="seller_product_amount",nullable=false,precision=19,scale=2) private BigDecimal sellerProductAmount=BigDecimal.ZERO;
    @Column(name="shipping_amount",nullable=false,precision=19,scale=2) private BigDecimal shippingAmount;
    @Column(name="total_amount",nullable=false,precision=19,scale=2) private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private SellerOrderStatus status=SellerOrderStatus.PENDING_PAYMENT;
    @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
