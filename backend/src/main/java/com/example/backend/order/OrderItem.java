package com.example.backend.order;

import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.catalog.inventory.ProductVariant;
import com.example.backend.catalog.product.Product;
import com.example.backend.profile.seller.SellerProfile;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name="order_items")
@Getter @Setter @NoArgsConstructor
public class OrderItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private MarketplaceOrder order;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seller_order_id",nullable=false) private SellerOrder sellerOrder;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="variant_id",nullable=false) private ProductVariant variant;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seller_id",nullable=false) private SellerProfile seller;
    @Column(name="product_name",nullable=false,length=255) private String productName;
    @Column(nullable=false,length=120) private String sku;
    @Column(name="seller_name",nullable=false,length=180) private String sellerName;
    @Enumerated(EnumType.STRING) @Column(name="fulfillment_type",nullable=false,length=40) private FulfillmentType fulfillmentType;
    @Column(nullable=false) private int quantity;
    @Column(name="unit_price",nullable=false,precision=19,scale=2) private BigDecimal unitPrice;
    @Column(name="line_subtotal",nullable=false,precision=19,scale=2) private BigDecimal lineSubtotal;
    @Column(name="agent_commission_snapshot",nullable=false,precision=19,scale=2) private BigDecimal agentCommissionSnapshot=BigDecimal.ZERO;
    @Column(name="platform_fee_snapshot",nullable=false,precision=19,scale=2) private BigDecimal platformFeeSnapshot=BigDecimal.ZERO;
    @Column(name="seller_amount_snapshot",nullable=false,precision=19,scale=2) private BigDecimal sellerAmountSnapshot=BigDecimal.ZERO;
    @Column(name="attributed",nullable=false) private boolean attributed=false;
}
