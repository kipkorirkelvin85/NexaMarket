CREATE TABLE product_inquiries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    buyer_user_id BIGINT NOT NULL,
    seller_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    closed_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_product_inquiries_buyer FOREIGN KEY (buyer_user_id) REFERENCES users(id),
    CONSTRAINT fk_product_inquiries_seller FOREIGN KEY (seller_id) REFERENCES seller_profiles(id),
    CONSTRAINT fk_product_inquiries_product FOREIGN KEY (product_id) REFERENCES products(id),
    INDEX idx_product_inquiries_buyer_created (buyer_user_id, created_at),
    INDEX idx_product_inquiries_seller_status_created (seller_id, status, created_at),
    INDEX idx_product_inquiries_product (product_id)
);

CREATE TABLE product_inquiry_messages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    inquiry_id BIGINT NOT NULL,
    author_user_id BIGINT NOT NULL,
    sender_type VARCHAR(20) NOT NULL,
    message_body TEXT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_product_inquiry_messages_inquiry FOREIGN KEY (inquiry_id) REFERENCES product_inquiries(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_inquiry_messages_author FOREIGN KEY (author_user_id) REFERENCES users(id),
    INDEX idx_product_inquiry_messages_inquiry_created (inquiry_id, created_at)
);
