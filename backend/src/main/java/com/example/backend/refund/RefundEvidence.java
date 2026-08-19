package com.example.backend.refund;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "refund_evidence")
@Getter @Setter @NoArgsConstructor
public class RefundEvidence {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "refund_request_id", nullable = false) private RefundRequest refundRequest;
    @Column(name = "evidence_type", nullable = false, length = 40) private String evidenceType = "URL";
    @Column(name = "reference_url", length = 1000) private String referenceUrl;
    @Column(name = "note", length = 500) private String note;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
}
