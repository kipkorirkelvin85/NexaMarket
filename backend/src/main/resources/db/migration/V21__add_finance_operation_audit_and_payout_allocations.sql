CREATE TABLE seller_settlement_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    seller_settlement_id BIGINT NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    note VARCHAR(500) NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_seller_settlement_events_time (seller_settlement_id, occurred_at, id),
    CONSTRAINT fk_seller_settlement_events_settlement FOREIGN KEY (seller_settlement_id) REFERENCES seller_settlements(id)
);
CREATE TABLE agent_commission_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    agent_commission_id BIGINT NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    note VARCHAR(500) NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_agent_commission_events_time (agent_commission_id, occurred_at, id),
    CONSTRAINT fk_agent_commission_events_commission FOREIGN KEY (agent_commission_id) REFERENCES agent_commissions(id)
);
CREATE TABLE agent_payout_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    agent_payout_id BIGINT NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    note VARCHAR(500) NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_agent_payout_events_time (agent_payout_id, occurred_at, id),
    CONSTRAINT fk_agent_payout_events_payout FOREIGN KEY (agent_payout_id) REFERENCES agent_payouts(id)
);
CREATE TABLE agent_payout_commissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payout_id BIGINT NOT NULL,
    commission_id BIGINT NOT NULL,
    allocated_amount DECIMAL(19,2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_agent_payout_commissions_payout FOREIGN KEY (payout_id) REFERENCES agent_payouts(id),
    CONSTRAINT fk_agent_payout_commissions_commission FOREIGN KEY (commission_id) REFERENCES agent_commissions(id),
    CONSTRAINT uk_agent_payout_commission UNIQUE (payout_id, commission_id),
    CONSTRAINT chk_agent_payout_commission_amount CHECK (allocated_amount > 0),
    KEY idx_agent_payout_commissions_payout (payout_id),
    KEY idx_agent_payout_commissions_commission (commission_id)
);
