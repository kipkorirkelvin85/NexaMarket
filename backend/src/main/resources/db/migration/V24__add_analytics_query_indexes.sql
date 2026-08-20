-- Reporting queries filter by these authoritative business timestamps. Existing
-- transactional indexes are retained; these additions avoid full scans as history grows.
CREATE INDEX idx_financial_snapshots_paid_status
    ON financial_snapshots (paid_at, collection_status);
CREATE INDEX idx_orders_created_status
    ON orders (created_at, status);
CREATE INDEX idx_shipments_updated_status
    ON shipments (updated_at, status);
CREATE INDEX idx_refund_requests_requested_status
    ON refund_requests (requested_at, status);
CREATE INDEX idx_refund_requests_completed
    ON refund_requests (completed_at);
CREATE INDEX idx_agent_commissions_agent_created
    ON agent_commissions (agent_id, created_at);
