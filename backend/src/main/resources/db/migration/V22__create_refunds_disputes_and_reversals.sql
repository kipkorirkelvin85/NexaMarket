CREATE TABLE refund_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    buyer_user_id BIGINT NOT NULL,
    request_number VARCHAR(50) NOT NULL,
    type VARCHAR(30) NOT NULL DEFAULT 'REFUND',
    status VARCHAR(30) NOT NULL DEFAULT 'REQUESTED',
    reason_code VARCHAR(50) NOT NULL,
    reason_details VARCHAR(1000) NULL,
    requested_amount DECIMAL(19,2) NOT NULL,
    approved_amount DECIMAL(19,2) NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'KES',
    admin_note VARCHAR(1000) NULL,
    provider VARCHAR(60) NULL,
    provider_reference VARCHAR(160) NULL,
    requested_at TIMESTAMP(6) NOT NULL,
    reviewed_at TIMESTAMP(6) NULL,
    approved_at TIMESTAMP(6) NULL,
    rejected_at TIMESTAMP(6) NULL,
    processing_at TIMESTAMP(6) NULL,
    completed_at TIMESTAMP(6) NULL,
    cancelled_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_requests_number (request_number),
    KEY idx_refund_requests_order (order_id),
    KEY idx_refund_requests_buyer_created (buyer_user_id, created_at),
    KEY idx_refund_requests_status_created (status, created_at),
    CONSTRAINT fk_refund_requests_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_refund_requests_buyer FOREIGN KEY (buyer_user_id) REFERENCES users(id),
    CONSTRAINT chk_refund_requested_amount CHECK (requested_amount > 0),
    CONSTRAINT chk_refund_approved_amount CHECK (approved_amount IS NULL OR approved_amount > 0)
);

CREATE TABLE refund_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    refund_request_id BIGINT NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    note VARCHAR(1000) NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_refund_events_request_time (refund_request_id, occurred_at, id),
    CONSTRAINT fk_refund_events_request FOREIGN KEY (refund_request_id) REFERENCES refund_requests(id)
);

CREATE TABLE refund_evidence (
    id BIGINT NOT NULL AUTO_INCREMENT,
    refund_request_id BIGINT NOT NULL,
    evidence_type VARCHAR(40) NOT NULL DEFAULT 'URL',
    reference_url VARCHAR(1000) NULL,
    note VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_refund_evidence_request (refund_request_id),
    CONSTRAINT fk_refund_evidence_request FOREIGN KEY (refund_request_id) REFERENCES refund_requests(id)
);

CREATE TABLE refund_seller_allocations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    refund_request_id BIGINT NOT NULL,
    seller_order_id BIGINT NOT NULL,
    financial_snapshot_id BIGINT NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'KES',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_refund_allocations_request FOREIGN KEY (refund_request_id) REFERENCES refund_requests(id),
    CONSTRAINT fk_refund_allocations_seller_order FOREIGN KEY (seller_order_id) REFERENCES seller_orders(id),
    CONSTRAINT fk_refund_allocations_snapshot FOREIGN KEY (financial_snapshot_id) REFERENCES financial_snapshots(id),
    CONSTRAINT uk_refund_allocation_request_seller UNIQUE (refund_request_id, seller_order_id),
    CONSTRAINT chk_refund_allocation_amount CHECK (amount > 0),
    KEY idx_refund_allocations_request (refund_request_id),
    KEY idx_refund_allocations_seller_order (seller_order_id)
);
