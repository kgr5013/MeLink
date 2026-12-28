-- [도윤 메모] 결제 도메인을 팀 공식 스키마(v3 ERD)에 맞추는 마이그레이션 (2026-12-28)
-- 지금까지 결제 도메인은 혼자 설계한 컬럼명(plan_type/status/next_billing_at, billing_keys)을 써왔는데,
-- 팀 공식 스키마(01_schema_1228.sql에 이미 정의돼 있었음)는 plan_id/end_date/next_payment_at,
-- payment_methods 방식이었습니다. 01_schema_1228.sql이 CREATE TABLE IF NOT EXISTS라서
-- 이미 있던 내 subscriptions/payments 테이블은 조용히 안 바뀌고 넘어갔던 것이 원인입니다.
-- 방금 전 테스트 데이터를 전부 지워서(04_reset...) 지금 이 3개 테이블은 비어있으므로,
-- 데이터 이전 없이 구조만 v3로 다시 만듭니다.

-- 1) 기존(구) 구조의 테이블 삭제 (FK 때문에 자식 -> 부모 순서)
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS subscriptions;
DROP TABLE IF EXISTS billing_keys;

-- 2) v3 공식 구조로 재생성 (01_schema_1228.sql의 정의와 동일)
CREATE TABLE subscriptions (
    subscription_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '구독 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    plan_id BIGINT NOT NULL COMMENT '요금제 ID',
    start_date DATETIME NOT NULL COMMENT '시작 일시',
    end_date DATETIME NOT NULL COMMENT '종료 일시',
    status VARCHAR(30) NOT NULL COMMENT '구독 상태',
    next_payment_at DATETIME NULL COMMENT '다음 결제 예정 일시',
    failed_payment_count TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '결제 실패 횟수',
    canceled_at DATETIME NULL COMMENT '취소 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (subscription_id),
    CONSTRAINT fk_subscriptions_member_id FOREIGN KEY (member_id) REFERENCES members (member_id),
    CONSTRAINT fk_subscriptions_plan_id FOREIGN KEY (plan_id) REFERENCES subscription_plans (plan_id),
    INDEX idx_subscriptions_status_next_payment_at (status, next_payment_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='구독 - 회원의 구독 상태·기간·정기결제 정보';

-- payment_methods는 01_schema_1228.sql이 오늘 이미 성공적으로 만들어뒀을 가능성이 높지만(새 테이블 이름이라
-- IF NOT EXISTS에 걸리지 않았음), 혹시 몰라 안전하게 IF NOT EXISTS로 한 번 더 확인합니다.
CREATE TABLE IF NOT EXISTS payment_methods (
    payment_method_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '결제 수단 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    customer_key VARCHAR(200) NOT NULL COMMENT '결제 고객 키',
    billing_key VARCHAR(1000) NULL COMMENT '빌링키(암호화, 카드 등록 전에는 NULL)',
    card_company VARCHAR(50) NULL COMMENT '카드사',
    card_number_masked VARCHAR(50) NULL COMMENT '마스킹 카드번호',
    is_active BOOLEAN NOT NULL DEFAULT FALSE COMMENT '활성화 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록 일시',
    PRIMARY KEY (payment_method_id),
    CONSTRAINT fk_payment_methods_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT uq_payment_methods_customer_key UNIQUE (customer_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='결제 수단 - 정기결제 결제 수단 및 빌링키';

CREATE TABLE payments (
    payment_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '결제 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    plan_id BIGINT NOT NULL COMMENT '요금제 ID',
    subscription_id BIGINT NULL COMMENT '구독 ID(첫 결제 승인 전에는 NULL)',
    payment_method_id BIGINT NULL COMMENT '결제 수단 ID',
    payment_key VARCHAR(200) NULL COMMENT '결제 승인 키',
    order_id VARCHAR(100) NOT NULL COMMENT '주문 ID',
    amount INT UNSIGNED NOT NULL COMMENT '결제 금액',
    status VARCHAR(30) NOT NULL COMMENT '결제 상태',
    payment_type VARCHAR(20) NOT NULL COMMENT '결제 유형',
    requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '요청 일시',
    approved_at DATETIME NULL COMMENT '승인 일시',
    canceled_at DATETIME NULL COMMENT '취소 일시',
    failure_reason VARCHAR(500) NULL COMMENT '실패 사유',
    PRIMARY KEY (payment_id),
    CONSTRAINT fk_payments_member_id FOREIGN KEY (member_id) REFERENCES members (member_id),
    CONSTRAINT fk_payments_plan_id FOREIGN KEY (plan_id) REFERENCES subscription_plans (plan_id),
    CONSTRAINT fk_payments_subscription_id FOREIGN KEY (subscription_id) REFERENCES subscriptions (subscription_id),
    CONSTRAINT fk_payments_payment_method_id FOREIGN KEY (payment_method_id) REFERENCES payment_methods (payment_method_id) ON DELETE SET NULL,
    CONSTRAINT uq_payments_order_id UNIQUE (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='결제 내역 - 구독 결제 요청·승인·취소 내역';

-- 3) 요금제 가격을 팀 확정 금액(4,500원)으로 맞춤 (기존 시드 데이터는 4,900원이었음)
UPDATE subscription_plans SET price = 4500 WHERE plan_name = 'PREMIUM_MONTHLY';
