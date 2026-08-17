CREATE TABLE referral_links (
    id BIGINT NOT NULL AUTO_INCREMENT,
    promotion_id BIGINT NOT NULL,
    referral_code VARCHAR(32) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_referral_links_promotion UNIQUE (promotion_id),
    CONSTRAINT uk_referral_links_code UNIQUE (referral_code),
    CONSTRAINT fk_referral_links_promotion FOREIGN KEY (promotion_id) REFERENCES agent_promotions(id),
    INDEX idx_referral_links_status (status)
);

CREATE TABLE referral_clicks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    referral_link_id BIGINT NOT NULL,
    attribution_token_hash CHAR(64) NOT NULL,
    clicked_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    expires_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_referral_clicks_token_hash UNIQUE (attribution_token_hash),
    CONSTRAINT fk_referral_clicks_link FOREIGN KEY (referral_link_id) REFERENCES referral_links(id),
    INDEX idx_referral_clicks_link_clicked (referral_link_id, clicked_at),
    INDEX idx_referral_clicks_expires (expires_at)
);
