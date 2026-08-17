package com.example.backend.referral;

import com.example.backend.agent.referral.ReferralLink;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "referral_clicks")
@Getter
@Setter
@NoArgsConstructor
public class ReferralClick {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "referral_link_id", nullable = false)
    private ReferralLink referralLink;

    @Column(name = "attribution_token_hash", nullable = false, unique = true, length = 64)
    private String attributionTokenHash;

    @Column(name = "clicked_at", nullable = false, insertable = false, updatable = false)
    private Instant clickedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
