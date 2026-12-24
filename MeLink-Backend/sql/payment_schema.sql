-- 결제/구독 도메인 테이블 (김도윤 작성, 2026-12-22)
-- 주의: 이 레포에는 schema 관리 도구(Flyway 등)나 다른 도메인의 CREATE TABLE문이 없어서,
-- member_id가 실제로 어느 테이블을 참조해야 하는지(members 테이블명/PK 컬럼명)는 팀이랑 맞춰야 함.
-- 일단 members(member_id) 기준으로 작성해뒀고, 실제 회원 테이블 스펙 나오면 FK 맞출 것.

CREATE TABLE billing_keys (
    billing_key_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id           BIGINT NOT NULL,
    billing_key         VARCHAR(255) NOT NULL,   -- 암호화된 값 저장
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
    plan_type         VARCHAR(20) NOT NULL,   -- FREE, PAID
    status            VARCHAR(20) NOT NULL,   -- ACTIVE, CANCELLED, EXPIRED
    started_at        DATETIME NOT NULL,
    next_billing_at   DATETIME,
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
    payment_key     VARCHAR(255),   -- 토스 승인 성공 후 채워짐
    order_id        VARCHAR(100) NOT NULL,
    amount          INT NOT NULL,
    status          VARCHAR(20) NOT NULL,   -- PENDING, SUCCESS, FAILED
    approved_at     DATETIME,
    fail_reason     VARCHAR(255),
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_payments_subscription_id (subscription_id),
    FOREIGN KEY (subscription_id) REFERENCES subscriptions(subscription_id)
);
