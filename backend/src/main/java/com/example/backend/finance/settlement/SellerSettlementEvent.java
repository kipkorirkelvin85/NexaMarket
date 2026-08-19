package com.example.backend.finance.settlement;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "seller_settlement_events")
@Getter @Setter @NoArgsConstructor
public class SellerSettlementEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "seller_settlement_id", nullable = false) private SellerSettlement settlement;
    @Column(name = "event_type", nullable = false, length = 60) private String eventType;
    @Column(name = "note", length = 500) private String note;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
}
