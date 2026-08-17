package com.example.backend.checkout;

import com.example.backend.address.BuyerAddress;
import com.example.backend.catalog.product.Product;
import com.example.backend.referral.ReferralClick;
import com.example.backend.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity @Table(name="checkout_sessions", uniqueConstraints=@UniqueConstraint(name="uk_checkout_buyer_idempotency",columnNames={"buyer_user_id","idempotency_key"}))
@Getter @Setter @NoArgsConstructor
public class CheckoutSession {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="buyer_user_id",nullable=false) private User buyer;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="address_id") private BuyerAddress address;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="referral_click_id") private ReferralClick referralClick;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="attributed_product_id") private Product attributedProduct;
    @Column(name="idempotency_key",nullable=false,length=120) private String idempotencyKey;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private CheckoutStatus status=CheckoutStatus.READY;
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
    @Column(name="expires_at",nullable=false) private Instant expiresAt;
    @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
