CREATE TABLE shipping_zones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    country VARCHAR(100) NOT NULL,
    city VARCHAR(120) NULL,
    priority INT NOT NULL DEFAULT 100,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_shipping_zones_code UNIQUE (code),
    INDEX idx_shipping_zones_match (active, country, city, priority)
);

CREATE TABLE shipping_rates (
    id BIGINT NOT NULL AUTO_INCREMENT,
    zone_id BIGINT NOT NULL,
    fulfillment_type VARCHAR(40) NOT NULL,
    base_fee DECIMAL(19,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_shipping_rate_zone_fulfillment UNIQUE (zone_id, fulfillment_type),
    CONSTRAINT fk_shipping_rates_zone FOREIGN KEY (zone_id) REFERENCES shipping_zones(id),
    CONSTRAINT chk_shipping_rates_fee CHECK (base_fee >= 0),
    INDEX idx_shipping_rates_zone_active (zone_id, active)
);

CREATE TABLE checkout_shipment_groups (
    id BIGINT NOT NULL AUTO_INCREMENT,
    checkout_session_id BIGINT NOT NULL,
    seller_id BIGINT NOT NULL,
    shipping_zone_id BIGINT NULL,
    seller_name VARCHAR(180) NOT NULL,
    fulfillment_type VARCHAR(40) NOT NULL,
    shipping_amount DECIMAL(19,2) NOT NULL,
    item_count INT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_checkout_shipment_session FOREIGN KEY (checkout_session_id) REFERENCES checkout_sessions(id) ON DELETE CASCADE,
    CONSTRAINT fk_checkout_shipment_seller FOREIGN KEY (seller_id) REFERENCES seller_profiles(id),
    CONSTRAINT fk_checkout_shipment_zone FOREIGN KEY (shipping_zone_id) REFERENCES shipping_zones(id),
    CONSTRAINT chk_checkout_shipment_amount CHECK (shipping_amount >= 0),
    CONSTRAINT chk_checkout_shipment_item_count CHECK (item_count > 0),
    INDEX idx_checkout_shipment_session (checkout_session_id),
    INDEX idx_checkout_shipment_seller (seller_id)
);

INSERT INTO shipping_zones (code, name, country, city, priority, active) VALUES
('KE_NAIROBI', 'Nairobi Metro', 'Kenya', 'Nairobi', 10, TRUE),
('KE_NATIONWIDE', 'Kenya Nationwide', 'Kenya', NULL, 100, TRUE);

INSERT INTO shipping_rates (zone_id, fulfillment_type, base_fee, active)
SELECT id, 'STANDARD_DELIVERY', 300.00, TRUE FROM shipping_zones WHERE code='KE_NAIROBI';
INSERT INTO shipping_rates (zone_id, fulfillment_type, base_fee, active)
SELECT id, 'LOCAL_DELIVERY', 200.00, TRUE FROM shipping_zones WHERE code='KE_NAIROBI';
INSERT INTO shipping_rates (zone_id, fulfillment_type, base_fee, active)
SELECT id, 'HEAVY_DELIVERY', 1500.00, TRUE FROM shipping_zones WHERE code='KE_NAIROBI';

INSERT INTO shipping_rates (zone_id, fulfillment_type, base_fee, active)
SELECT id, 'STANDARD_DELIVERY', 500.00, TRUE FROM shipping_zones WHERE code='KE_NATIONWIDE';
INSERT INTO shipping_rates (zone_id, fulfillment_type, base_fee, active)
SELECT id, 'LOCAL_DELIVERY', 400.00, TRUE FROM shipping_zones WHERE code='KE_NATIONWIDE';
INSERT INTO shipping_rates (zone_id, fulfillment_type, base_fee, active)
SELECT id, 'HEAVY_DELIVERY', 2500.00, TRUE FROM shipping_zones WHERE code='KE_NATIONWIDE';
