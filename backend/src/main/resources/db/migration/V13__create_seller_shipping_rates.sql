CREATE TABLE seller_shipping_rates (
    id BIGINT NOT NULL AUTO_INCREMENT,
    seller_id BIGINT NOT NULL,
    zone_id BIGINT NOT NULL,
    fulfillment_type VARCHAR(40) NOT NULL,
    base_fee DECIMAL(19,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_seller_shipping_rate UNIQUE (seller_id, zone_id, fulfillment_type),
    CONSTRAINT fk_seller_shipping_rate_seller FOREIGN KEY (seller_id) REFERENCES seller_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_seller_shipping_rate_zone FOREIGN KEY (zone_id) REFERENCES shipping_zones(id),
    CONSTRAINT chk_seller_shipping_rate_fee CHECK (base_fee >= 0),
    INDEX idx_seller_shipping_rate_lookup (seller_id, zone_id, fulfillment_type, active)
);

-- Preserve existing behaviour for current sellers by copying the 10A platform defaults
-- into seller-owned rates. Sellers can immediately change these values, set them to 0,
-- or disable a destination/method entirely.
INSERT INTO seller_shipping_rates (seller_id, zone_id, fulfillment_type, base_fee, active)
SELECT sp.id, sr.zone_id, sr.fulfillment_type, sr.base_fee, sr.active
FROM seller_profiles sp
CROSS JOIN shipping_rates sr;
