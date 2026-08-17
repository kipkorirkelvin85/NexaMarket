package com.example.backend.catalog.inventory;
import com.example.backend.catalog.product.Product; import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant;
@Entity @Table(name="product_variants") @Getter @Setter @NoArgsConstructor
public class ProductVariant {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
 @Column(nullable=false,unique=true,length=120) private String sku;
 @Column(nullable=false,length=160) private String name;
 @Column(name="price_override",precision=19,scale=2) private BigDecimal priceOverride;
 @Column(nullable=false) private boolean active=true;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
