package com.example.backend.catalog.inventory;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="product_variant_attributes") @Getter @Setter @NoArgsConstructor
public class ProductVariantAttribute {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="variant_id",nullable=false) private ProductVariant variant;
 @Column(name="attribute_key",nullable=false,length=80) private String key;
 @Column(name="attribute_value",nullable=false,length=255) private String value;
}
