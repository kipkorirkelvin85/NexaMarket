CREATE TABLE marketplace_settings (
    id BIGINT NOT NULL,
    minimum_agent_payout DECIMAL(19,2) NOT NULL DEFAULT 10.00,
    ordering_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    seller_registration_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    agent_registration_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    product_submissions_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    maintenance_mode BOOLEAN NOT NULL DEFAULT FALSE,
    support_email VARCHAR(255) NULL,
    support_phone VARCHAR(50) NULL,
    buyer_support_message VARCHAR(1000) NULL,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO marketplace_settings (
    id, minimum_agent_payout, ordering_enabled, seller_registration_enabled,
    agent_registration_enabled, product_submissions_enabled, maintenance_mode,
    support_email, support_phone, buyer_support_message
) VALUES (
    1, 10.00, TRUE, TRUE, TRUE, TRUE, FALSE,
    NULL, NULL, NULL
);
