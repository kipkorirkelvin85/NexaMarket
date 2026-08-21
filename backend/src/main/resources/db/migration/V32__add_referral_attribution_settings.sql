ALTER TABLE marketplace_settings
    ADD COLUMN referral_attribution_days INT NOT NULL DEFAULT 30 AFTER minimum_agent_payout,
    ADD COLUMN referral_attribution_model VARCHAR(30) NOT NULL DEFAULT 'MOST_RECENT_VALID' AFTER referral_attribution_days;
