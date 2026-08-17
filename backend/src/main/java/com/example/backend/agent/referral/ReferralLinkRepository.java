package com.example.backend.agent.referral;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReferralLinkRepository extends JpaRepository<ReferralLink, Long> {
    Optional<ReferralLink> findByPromotionId(Long promotionId);
    Optional<ReferralLink> findByReferralCodeAndStatus(String referralCode, ReferralLinkStatus status);
    boolean existsByReferralCode(String referralCode);
}
