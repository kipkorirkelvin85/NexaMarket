package com.example.backend.referral;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ReferralClickRepository extends JpaRepository<ReferralClick, Long> {
    long countByReferralLinkId(Long referralLinkId);
    Optional<ReferralClick> findByAttributionTokenHash(String attributionTokenHash);
}
