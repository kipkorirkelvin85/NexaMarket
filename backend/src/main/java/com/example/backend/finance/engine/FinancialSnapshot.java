package com.example.backend.finance.engine;

import com.example.backend.order.SellerOrder;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="financial_snapshots")
@Getter @Setter @NoArgsConstructor
public class FinancialSnapshot {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seller_order_id",nullable=false,unique=true) private SellerOrder sellerOrder;
 @Column(name="product_subtotal",nullable=false,precision=19,scale=2) private BigDecimal productSubtotal=BigDecimal.ZERO;
 @Column(name="shipping_fee",nullable=false,precision=19,scale=2) private BigDecimal shippingFee=BigDecimal.ZERO;
 @Column(name="buyer_total",nullable=false,precision=19,scale=2) private BigDecimal buyerTotal=BigDecimal.ZERO;
 @Column(name="agent_commission",nullable=false,precision=19,scale=2) private BigDecimal agentCommission=BigDecimal.ZERO;
 @Column(name="platform_fee",nullable=false,precision=19,scale=2) private BigDecimal platformFee=BigDecimal.ZERO;
 @Column(name="seller_product_amount",nullable=false,precision=19,scale=2) private BigDecimal sellerProductAmount=BigDecimal.ZERO;
 @Column(name="processing_fee",nullable=false,precision=19,scale=2) private BigDecimal processingFee=BigDecimal.ZERO;
 @Column(name="refund_amount",nullable=false,precision=19,scale=2) private BigDecimal refundAmount=BigDecimal.ZERO;
 @Column(name="net_collected",nullable=false,precision=19,scale=2) private BigDecimal netCollected=BigDecimal.ZERO;
 @Enumerated(EnumType.STRING) @Column(name="collection_status",nullable=false,length=30) private CollectionStatus collectionStatus=CollectionStatus.UNPAID;
 @Enumerated(EnumType.STRING) @Column(name="settlement_status",nullable=false,length=30) private SettlementStatus settlementStatus=SettlementStatus.NOT_ELIGIBLE;
 @Column(name="delivered_at") private Instant deliveredAt;
 @Column(name="paid_at") private Instant paidAt;
 @Column(name="eligible_at") private Instant eligibleAt;
 @Column(name="settled_at") private Instant settledAt;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
