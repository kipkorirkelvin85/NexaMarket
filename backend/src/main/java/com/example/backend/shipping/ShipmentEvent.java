package com.example.backend.shipping;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Table(name="shipment_events") @Getter @Setter @NoArgsConstructor
public class ShipmentEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="shipment_id",nullable=false) private Shipment shipment;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=40) private ShipmentStatus status;
 @Column(name="event_type",nullable=false,length=60) private String eventType;
 @Column(length=500) private String note;
 @Column(name="occurred_at",nullable=false) private Instant occurredAt;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
}
