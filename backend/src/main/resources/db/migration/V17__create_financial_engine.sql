CREATE TABLE financial_snapshots (
 id BIGINT NOT NULL AUTO_INCREMENT,
 seller_order_id BIGINT NOT NULL,
 product_subtotal DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 shipping_fee DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 buyer_total DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 agent_commission DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 platform_fee DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 seller_product_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 processing_fee DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 refund_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 net_collected DECIMAL(19,2) NOT NULL DEFAULT 0.00,
 collection_status VARCHAR(30) NOT NULL DEFAULT 'UNPAID',
 settlement_status VARCHAR(30) NOT NULL DEFAULT 'NOT_ELIGIBLE',
 delivered_at TIMESTAMP(6) NULL,
 paid_at TIMESTAMP(6) NULL,
 eligible_at TIMESTAMP(6) NULL,
 settled_at TIMESTAMP(6) NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 PRIMARY KEY (id),
 UNIQUE KEY uk_financial_snapshots_seller_order (seller_order_id),
 CONSTRAINT fk_financial_snapshots_seller_order FOREIGN KEY (seller_order_id) REFERENCES seller_orders(id)
);

CREATE TABLE financial_events (
 id BIGINT NOT NULL AUTO_INCREMENT,
 financial_snapshot_id BIGINT NOT NULL,
 event_type VARCHAR(60) NOT NULL,
 note VARCHAR(500) NULL,
 occurred_at TIMESTAMP(6) NOT NULL,
 PRIMARY KEY (id),
 KEY idx_financial_events_snapshot_time (financial_snapshot_id,occurred_at,id),
 CONSTRAINT fk_financial_events_snapshot FOREIGN KEY (financial_snapshot_id) REFERENCES financial_snapshots(id)
);

INSERT INTO financial_snapshots (
 seller_order_id,product_subtotal,shipping_fee,buyer_total,agent_commission,platform_fee,seller_product_amount,
 processing_fee,refund_amount,net_collected,collection_status,settlement_status
)
SELECT
 so.id,so.item_subtotal,so.shipping_amount,so.total_amount,so.agent_commission_amount,so.platform_fee_amount,so.seller_product_amount,
 0.00,0.00,0.00,'UNPAID',
 CASE WHEN so.status='CANCELLED' THEN 'CANCELLED' ELSE 'NOT_ELIGIBLE' END
FROM seller_orders so;

INSERT INTO financial_events(financial_snapshot_id,event_type,note,occurred_at)
SELECT id,'SNAPSHOT_BACKFILLED','Financial snapshot backfilled from SellerOrder commercial values during V17 migration.',CURRENT_TIMESTAMP(6)
FROM financial_snapshots;
