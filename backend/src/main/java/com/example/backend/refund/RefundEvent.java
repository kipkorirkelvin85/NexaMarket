package com.example.backend.refund;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "refund_events")
@Getter @Setter @NoArgsConstructor
public class RefundEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "refund_request_id", nullable = false) private RefundRequest refundRequest;
    @Column(name = "event_type", nullable = false, length = 60) private String eventType;
    @Column(name = "note", length = 1000) private String note;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
}
