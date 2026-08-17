package com.example.backend.finance.engine;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name="financial_events")
@Getter @Setter @NoArgsConstructor
public class FinancialEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="financial_snapshot_id",nullable=false) private FinancialSnapshot financialSnapshot;
 @Column(name="event_type",nullable=false,length=60) private String eventType;
 @Column(name="note",length=500) private String note;
 @Column(name="occurred_at",nullable=false) private Instant occurredAt;
}
