package com.example.backend.catalog.inventory;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Entity @Table(name="inventory_movements") @Getter @Setter @NoArgsConstructor
public class InventoryMovement {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="inventory_item_id",nullable=false) private InventoryItem inventoryItem;
 @Enumerated(EnumType.STRING) @Column(name="movement_type",nullable=false,length=40) private InventoryMovementType movementType;
 @Column(nullable=false) private int quantity;
 @Column(length=160) private String reference;
 @Column(length=500) private String note;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
}
