ALTER TABLE products
    ADD COLUMN governance_previous_status VARCHAR(30) NULL AFTER status,
    ADD COLUMN moderation_reason_code VARCHAR(80) NULL AFTER governance_previous_status,
    ADD COLUMN moderation_public_message VARCHAR(500) NULL AFTER moderation_reason_code,
    ADD COLUMN suspended_at TIMESTAMP NULL AFTER moderation_public_message,
    ADD COLUMN suspended_by_admin_user_id BIGINT NULL AFTER suspended_at,
    ADD CONSTRAINT fk_products_suspended_by_admin
        FOREIGN KEY (suspended_by_admin_user_id) REFERENCES users(id),
    ADD INDEX idx_products_governance_status (status, updated_at),
    ADD INDEX idx_products_seller_status (seller_id, status);

CREATE TABLE product_moderation_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    admin_user_id BIGINT NOT NULL,
    action VARCHAR(40) NOT NULL,
    previous_status VARCHAR(30) NOT NULL,
    new_status VARCHAR(30) NOT NULL,
    reason_code VARCHAR(80) NULL,
    admin_note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_product_moderation_event_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_product_moderation_event_admin FOREIGN KEY (admin_user_id) REFERENCES users(id),
    INDEX idx_product_moderation_event_product_date (product_id, created_at),
    INDEX idx_product_moderation_event_admin_date (admin_user_id, created_at)
);

ALTER TABLE category_attribute_definitions
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE AFTER filterable,
    ADD INDEX idx_category_attributes_category_active (category_id, active, display_order);
