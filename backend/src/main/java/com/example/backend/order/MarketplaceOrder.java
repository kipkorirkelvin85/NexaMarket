package com.example.backend.order;

import com.example.backend.catalog.product.Product;
import com.example.backend.checkout.CheckoutSession;
import com.example.backend.referral.ReferralClick;
import com.example.backend.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="orders")
@Getter @Setter @NoArgsConstructor
public class MarketplaceOrder {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="order_number",nullable=false,unique=true,length=40) private String orderNumber;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="buyer_user_id",nullable=false) private User buyer;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="checkout_session_id",nullable=false,unique=true) private CheckoutSession checkoutSession;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="referral_click_id") private ReferralClick referralClick;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="attributed_product_id") private Product attributedProduct;
    @Column(name="agent_code_snapshot",length=64) private String agentCodeSnapshot;
    @Column(name="referral_code_snapshot",length=32) private String referralCodeSnapshot;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private OrderStatus status=OrderStatus.PENDING_PAYMENT;
    @Column(nullable=false,precision=19,scale=2) private BigDecimal subtotal;
    @Column(name="shipping_amount",nullable=false,precision=19,scale=2) private BigDecimal shippingAmount;
    @Column(name="total_amount",nullable=false,precision=19,scale=2) private BigDecimal totalAmount;
    @Column(name="recipient_name",length=160) private String recipientName;
    @Column(name="phone_number",length=32) private String phoneNumber;
    @Column(length=100) private String country;
    @Column(length=120) private String city;
    @Column(length=160) private String area;
    @Column(name="address_line_1",length=255) private String addressLine1;
    @Column(name="address_line_2",length=255) private String addressLine2;
    @Column(name="delivery_instructions",length=500) private String deliveryInstructions;
    @Column(name="payment_due_at",nullable=false) private Instant paymentDueAt;
    @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
