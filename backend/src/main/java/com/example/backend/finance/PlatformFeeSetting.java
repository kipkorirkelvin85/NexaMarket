package com.example.backend.finance;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="platform_fee_settings")
@Getter @Setter @NoArgsConstructor
public class PlatformFeeSetting {
    @Id private Long id;
    @Column(name="fee_percent",nullable=false,precision=7,scale=4) private BigDecimal feePercent;
    @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
