package com.example.backend.trustsafety;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Entity @Table(name="risk_case_links") @Getter @Setter @NoArgsConstructor
public class RiskCaseLink { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="risk_case_id") private RiskCase riskCase; @Column(name="entity_type",nullable=false,length=60) private String entityType; @Column(name="entity_id",nullable=false,length=100) private String entityId; @Column(name="created_at",insertable=false,updatable=false) private Instant createdAt; }
