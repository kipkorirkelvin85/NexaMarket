CREATE TABLE buyer_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    preferred_city VARCHAR(120) NULL,
    marketing_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_buyer_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_buyer_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE seller_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    business_name VARCHAR(180) NOT NULL,
    business_description VARCHAR(1200) NULL,
    business_phone VARCHAR(32) NOT NULL,
    country VARCHAR(100) NOT NULL,
    city VARCHAR(120) NOT NULL,
    address_line VARCHAR(255) NULL,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_seller_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_seller_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_seller_profiles_verification (verification_status),
    INDEX idx_seller_profiles_status (status),
    INDEX idx_seller_profiles_city (city)
);

CREATE TABLE agent_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    agent_code VARCHAR(24) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(32) NOT NULL,
    city VARCHAR(120) NOT NULL,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_agent_profiles_user UNIQUE (user_id),
    CONSTRAINT uk_agent_profiles_code UNIQUE (agent_code),
    CONSTRAINT fk_agent_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_agent_profiles_verification (verification_status),
    INDEX idx_agent_profiles_status (status),
    INDEX idx_agent_profiles_city (city)
);
