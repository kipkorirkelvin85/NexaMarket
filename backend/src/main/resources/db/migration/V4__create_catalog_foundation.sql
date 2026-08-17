CREATE TABLE categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    parent_id BIGINT NULL,
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(140) NOT NULL,
    description VARCHAR(500) NULL,
    display_order INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_slug (slug),
    CONSTRAINT fk_categories_parent FOREIGN KEY (parent_id) REFERENCES categories(id)
);

CREATE TABLE category_attribute_definitions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_id BIGINT NOT NULL,
    attribute_key VARCHAR(80) NOT NULL,
    label VARCHAR(120) NOT NULL,
    type VARCHAR(20) NOT NULL,
    required BOOLEAN NOT NULL DEFAULT FALSE,
    filterable BOOLEAN NOT NULL DEFAULT FALSE,
    options_json TEXT NULL,
    display_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_attr_key (category_id, attribute_key),
    CONSTRAINT fk_category_attribute_category FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    seller_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    name VARCHAR(180) NOT NULL,
    slug VARCHAR(220) NOT NULL,
    description TEXT NOT NULL,
    price DECIMAL(19,2) NOT NULL,
    agent_commission DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    fulfillment_type VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_products_slug (slug),
    KEY idx_products_seller (seller_id),
    KEY idx_products_category_status (category_id, status),
    CONSTRAINT fk_products_seller FOREIGN KEY (seller_id) REFERENCES seller_profiles(id),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id),
    CONSTRAINT chk_products_price CHECK (price > 0),
    CONSTRAINT chk_products_agent_commission CHECK (agent_commission >= 0 AND agent_commission <= price)
);

CREATE TABLE product_images (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    image_url VARCHAR(1000) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    KEY idx_product_images_product (product_id),
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);

CREATE TABLE product_attribute_values (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    attribute_definition_id BIGINT NOT NULL,
    attribute_value VARCHAR(1000) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_attribute (product_id, attribute_definition_id),
    CONSTRAINT fk_product_attribute_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_product_attribute_definition FOREIGN KEY (attribute_definition_id) REFERENCES category_attribute_definitions(id)
);

INSERT INTO categories (name, slug, description, display_order) VALUES
('Vehicles','vehicles','Cars, motorcycles and other vehicles',10),
('Fashion','fashion','Clothing, shoes, bags and accessories',20),
('Electronics','electronics','Phones, computers, TVs and electronics',30),
('Food & Groceries','food-groceries','Prepared food, groceries and beverages',40),
('Home & Living','home-living','Furniture, appliances and home products',50),
('Beauty & Personal Care','beauty-personal-care','Beauty, grooming and personal care products',60),
('Agriculture','agriculture','Farm produce, inputs, equipment and supplies',70);

INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'condition','Condition','SELECT',TRUE,TRUE,10 FROM categories WHERE slug='vehicles';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'make','Make','TEXT',TRUE,TRUE,20 FROM categories WHERE slug='vehicles';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'model','Model','TEXT',TRUE,TRUE,30 FROM categories WHERE slug='vehicles';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'year','Year','NUMBER',TRUE,TRUE,40 FROM categories WHERE slug='vehicles';

INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'brand','Brand','TEXT',FALSE,TRUE,10 FROM categories WHERE slug='fashion';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'color','Color','TEXT',FALSE,TRUE,20 FROM categories WHERE slug='fashion';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'size','Size','TEXT',FALSE,TRUE,30 FROM categories WHERE slug='fashion';

INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'brand','Brand','TEXT',FALSE,TRUE,10 FROM categories WHERE slug='electronics';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'model','Model','TEXT',FALSE,TRUE,20 FROM categories WHERE slug='electronics';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'warranty','Warranty','TEXT',FALSE,FALSE,30 FROM categories WHERE slug='electronics';

INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'unit','Selling Unit','TEXT',FALSE,TRUE,10 FROM categories WHERE slug='food-groceries';
INSERT INTO category_attribute_definitions (category_id, attribute_key, label, type, required, filterable, display_order)
SELECT id,'perishable','Perishable','BOOLEAN',FALSE,TRUE,20 FROM categories WHERE slug='food-groceries';
