CREATE TABLE agent_promotions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    agent_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_promotions_agent_product UNIQUE (agent_id, product_id),
    CONSTRAINT fk_agent_promotions_agent FOREIGN KEY (agent_id) REFERENCES agent_profiles(id),
    CONSTRAINT fk_agent_promotions_product FOREIGN KEY (product_id) REFERENCES products(id),
    INDEX idx_agent_promotions_agent_status (agent_id, status),
    INDEX idx_agent_promotions_product (product_id)
);
