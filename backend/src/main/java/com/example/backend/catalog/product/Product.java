package com.example.backend.catalog.product;
import com.example.backend.catalog.category.Category; import com.example.backend.catalog.common.FulfillmentType; import com.example.backend.catalog.governance.ProductModerationReason; import com.example.backend.profile.seller.SellerProfile; import com.example.backend.user.User; import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant;
@Entity @Table(name="products") @Getter @Setter @NoArgsConstructor
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seller_id",nullable=false) private SellerProfile seller;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="category_id",nullable=false) private Category category;
 @Column(nullable=false,length=180) private String name;
 @Column(nullable=false,unique=true,length=220) private String slug;
 @Column(nullable=false,columnDefinition="TEXT") private String description;
 @Column(nullable=false,precision=19,scale=2) private BigDecimal price;
 @Column(name="agent_commission",nullable=false,precision=19,scale=2) private BigDecimal agentCommission=BigDecimal.ZERO;
 @Enumerated(EnumType.STRING) @Column(name="fulfillment_type",nullable=false,length=40) private FulfillmentType fulfillmentType;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private ProductStatus status=ProductStatus.DRAFT;
 @Enumerated(EnumType.STRING) @Column(name="governance_previous_status",length=30) private ProductStatus governancePreviousStatus;
 @Enumerated(EnumType.STRING) @Column(name="moderation_reason_code",length=80) private ProductModerationReason moderationReasonCode;
 @Column(name="moderation_public_message",length=500) private String moderationPublicMessage;
 @Column(name="suspended_at") private Instant suspendedAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="suspended_by_admin_user_id") private User suspendedByAdmin;
 @Column(name="published_at") private Instant publishedAt;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
