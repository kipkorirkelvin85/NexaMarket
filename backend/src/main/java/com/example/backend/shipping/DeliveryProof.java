package com.example.backend.shipping;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Table(name="delivery_proofs") @Getter @Setter @NoArgsConstructor
public class DeliveryProof {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="shipment_id",nullable=false,unique=true) private Shipment shipment;
 @Column(name="proof_type",nullable=false,length=40) private String proofType;
 @Column(name="reference_url",length=500) private String referenceUrl;
 @Column(name="recipient_name",length=160) private String recipientName;
 @Column(length=500) private String notes;
 @Column(name="captured_at",nullable=false) private Instant capturedAt;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
}
