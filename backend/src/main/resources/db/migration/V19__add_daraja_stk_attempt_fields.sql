ALTER TABLE payment_attempts
    ADD COLUMN merchant_request_id VARCHAR(120) NULL AFTER provider_reference,
    ADD COLUMN checkout_request_id VARCHAR(160) NULL AFTER merchant_request_id;

CREATE INDEX idx_payment_attempts_merchant_request_id
    ON payment_attempts (merchant_request_id);

CREATE UNIQUE INDEX uk_payment_attempts_checkout_request_id
    ON payment_attempts (checkout_request_id);
