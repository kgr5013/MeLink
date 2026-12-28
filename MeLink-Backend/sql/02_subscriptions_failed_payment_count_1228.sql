-- WBS-PAYMENT-009: 정기결제 실패 시 "하루에 한 번씩, 최대 3회까지 재시도 후 만료" 정책을 위한 컬럼 추가
-- 여러 번 실행해도 안전합니다 (컬럼이 이미 있으면 건너뜀).
USE melink;

SET @failed_count_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'subscriptions' AND COLUMN_NAME = 'failed_payment_count'
);
SET @add_failed_count := IF(@failed_count_exists = 0,
    'ALTER TABLE subscriptions ADD COLUMN failed_payment_count TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT ''연속 결제 실패 횟수'' AFTER next_billing_at',
    'SELECT 1');
PREPARE stmt_add_failed_count FROM @add_failed_count;
EXECUTE stmt_add_failed_count;
DEALLOCATE PREPARE stmt_add_failed_count;
