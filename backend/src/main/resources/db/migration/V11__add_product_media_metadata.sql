ALTER TABLE product_images
    ADD COLUMN storage_key VARCHAR(255) NULL AFTER image_url,
    ADD COLUMN original_filename VARCHAR(255) NULL AFTER storage_key,
    ADD COLUMN content_type VARCHAR(100) NULL AFTER original_filename,
    ADD COLUMN file_size BIGINT NULL AFTER content_type,
    ADD UNIQUE KEY uk_product_images_storage_key (storage_key);
