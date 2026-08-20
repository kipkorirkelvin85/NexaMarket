CREATE TABLE buyer_wishlist_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    buyer_user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_buyer_wishlist_user FOREIGN KEY (buyer_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_buyer_wishlist_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT uq_buyer_wishlist_product UNIQUE (buyer_user_id, product_id),
    INDEX idx_buyer_wishlist_user_created (buyer_user_id, created_at, id),
    INDEX idx_buyer_wishlist_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
