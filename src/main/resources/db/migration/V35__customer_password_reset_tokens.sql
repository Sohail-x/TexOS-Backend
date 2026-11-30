CREATE TABLE customer_password_reset_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_customer_password_reset_token_hash (token_hash),
    KEY idx_customer_password_reset_customer (customer_id),
    KEY idx_customer_password_reset_expiry (expires_at),
    CONSTRAINT fk_customer_password_reset_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id)
);
