
CREATE TABLE billing_keys (
    billing_key_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id           BIGINT NOT NULL,
    billing_key         VARCHAR(255) NOT NULL,
    card_company        VARCHAR(50),
    card_number_masked  VARCHAR(50),
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_billing_keys_member_id (member_id)
);

CREATE TABLE subscriptions (
    subscription_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id         BIGINT NOT NULL,
    billing_key_id    BIGINT,
    plan_type         VARCHAR(20) NOT NULL,
    status            VARCHAR(20) NOT NULL,
    started_at        DATETIME NOT NULL,
    next_billing_at   DATETIME,
    failed_payment_count TINYINT UNSIGNED NOT NULL DEFAULT 0,
    cancelled_at      DATETIME,
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_subscriptions_member_id (member_id),
    INDEX idx_subscriptions_status_next_billing (status, next_billing_at),
    FOREIGN KEY (billing_key_id) REFERENCES billing_keys(billing_key_id)
);

CREATE TABLE payments (
    payment_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    subscription_id BIGINT NOT NULL,
    payment_key     VARCHAR(255),
    order_id        VARCHAR(100) NOT NULL,
    amount          INT NOT NULL,
    status          VARCHAR(20) NOT NULL,
    approved_at     DATETIME,
    fail_reason     VARCHAR(255),
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_payments_subscription_id (subscription_id),
    FOREIGN KEY (subscription_id) REFERENCES subscriptions(subscription_id)
);

