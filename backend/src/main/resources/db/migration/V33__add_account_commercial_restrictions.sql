ALTER TABLE users
    ADD COLUMN commercial_restriction VARCHAR(30) NOT NULL DEFAULT 'NONE',
    ADD COLUMN restricted_at TIMESTAMP(6) NULL,
    ADD COLUMN restriction_reason VARCHAR(500) NULL;
