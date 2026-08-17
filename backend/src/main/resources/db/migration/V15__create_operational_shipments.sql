CREATE TABLE shipments (
 id BIGINT NOT NULL AUTO_INCREMENT,
 seller_order_id BIGINT NOT NULL,
 status VARCHAR(40) NOT NULL,
 fulfillment_type VARCHAR(40) NOT NULL,
 shipping_zone_code VARCHAR(80) NULL,
 shipping_zone_name VARCHAR(160) NULL,
 shipping_amount DECIMAL(19,2) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 PRIMARY KEY (id),
 CONSTRAINT uk_shipments_seller_order UNIQUE (seller_order_id),
 CONSTRAINT fk_shipments_seller_order FOREIGN KEY (seller_order_id) REFERENCES seller_orders(id)
);
CREATE TABLE shipment_events (
 id BIGINT NOT NULL AUTO_INCREMENT,
 shipment_id BIGINT NOT NULL,
 status VARCHAR(40) NOT NULL,
 event_type VARCHAR(60) NOT NULL,
 note VARCHAR(500) NULL,
 occurred_at TIMESTAMP(6) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 PRIMARY KEY (id),
 INDEX idx_shipment_events_shipment_time (shipment_id,occurred_at,id),
 CONSTRAINT fk_shipment_events_shipment FOREIGN KEY (shipment_id) REFERENCES shipments(id)
);
CREATE TABLE delivery_proofs (
 id BIGINT NOT NULL AUTO_INCREMENT,
 shipment_id BIGINT NOT NULL,
 proof_type VARCHAR(40) NOT NULL,
 reference_url VARCHAR(500) NULL,
 recipient_name VARCHAR(160) NULL,
 notes VARCHAR(500) NULL,
 captured_at TIMESTAMP(6) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 PRIMARY KEY (id),
 CONSTRAINT uk_delivery_proofs_shipment UNIQUE (shipment_id),
 CONSTRAINT fk_delivery_proofs_shipment FOREIGN KEY (shipment_id) REFERENCES shipments(id)
);
