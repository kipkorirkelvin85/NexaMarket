CREATE TABLE platform_fee_settings (
    id BIGINT NOT NULL,
    fee_percent DECIMAL(7,4) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id)
);

INSERT INTO platform_fee_settings (id, fee_percent) VALUES (1, 5.0000);

ALTER TABLE order_items
    ADD COLUMN platform_fee_snapshot DECIMAL(19,2) NOT NULL DEFAULT 0.00 AFTER agent_commission_snapshot,
    ADD COLUMN seller_amount_snapshot DECIMAL(19,2) NOT NULL DEFAULT 0.00 AFTER platform_fee_snapshot;

ALTER TABLE seller_orders
    ADD COLUMN agent_commission_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00 AFTER item_subtotal,
    ADD COLUMN platform_fee_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00 AFTER agent_commission_amount,
    ADD COLUMN seller_product_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00 AFTER platform_fee_amount;
