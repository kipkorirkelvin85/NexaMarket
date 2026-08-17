package com.example.backend.catalog.inventory;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Entity @Table(name="inventory_items") @Getter @Setter @NoArgsConstructor
public class InventoryItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="variant_id",nullable=false,unique=true) private ProductVariant variant;
 @Column(name="on_hand_quantity",nullable=false) private int onHandQuantity;
 @Column(name="reserved_quantity",nullable=false) private int reservedQuantity;
 @Column(name="sold_quantity",nullable=false) private int soldQuantity;
 @Version @Column(nullable=false) private long version;
 @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
 public int availableQuantity(){return onHandQuantity-reservedQuantity;}
}
