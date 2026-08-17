package com.example.backend.shipping;
import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.order.SellerOrder;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="shipments") @Getter @Setter @NoArgsConstructor
public class Shipment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="seller_order_id",nullable=false,unique=true) private SellerOrder sellerOrder;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=40) private ShipmentStatus status=ShipmentStatus.PENDING;
 @Enumerated(EnumType.STRING) @Column(name="fulfillment_type",nullable=false,length=40) private FulfillmentType fulfillmentType;
 @Column(name="shipping_zone_code",length=80) private String shippingZoneCode;
 @Column(name="shipping_zone_name",length=160) private String shippingZoneName;
 @Column(name="shipping_amount",nullable=false,precision=19,scale=2) private BigDecimal shippingAmount;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
