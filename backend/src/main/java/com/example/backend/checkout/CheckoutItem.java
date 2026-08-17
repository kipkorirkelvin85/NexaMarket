package com.example.backend.checkout;

import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.catalog.inventory.ProductVariant;
import com.example.backend.catalog.product.Product;
import com.example.backend.profile.seller.SellerProfile;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name="checkout_items") @Getter @Setter @NoArgsConstructor
public class CheckoutItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="checkout_session_id",nullable=false) private CheckoutSession checkoutSession;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="variant_id",nullable=false) private ProductVariant variant;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seller_id",nullable=false) private SellerProfile seller;
    @Column(name="product_name",nullable=false,length=255) private String productName;
    @Column(nullable=false,length=120) private String sku;
    @Enumerated(EnumType.STRING) @Column(name="fulfillment_type",nullable=false,length=40) private FulfillmentType fulfillmentType;
    @Column(nullable=false) private int quantity;
    @Column(name="unit_price",nullable=false,precision=19,scale=2) private BigDecimal unitPrice;
    @Column(name="line_subtotal",nullable=false,precision=19,scale=2) private BigDecimal lineSubtotal;
}
