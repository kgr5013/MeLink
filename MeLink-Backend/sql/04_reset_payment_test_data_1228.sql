-- [도윤 메모] 결제 테스트 데이터 초기화용 (2026-12-28)
-- 오늘 오전에 9,900원으로 테스트했던 구독/결제 기록을 지우고,
-- 4,500원으로 완전히 새로 구독 테스트를 해보기 위한 스크립트입니다.
-- FK 때문에 삭제 순서 중요: payments -> subscriptions -> billing_keys
-- (payments.subscription_id가 subscriptions를 참조하고,
--  subscriptions.billing_key_id가 billing_keys를 참조해서 이 순서로 지워야 함)

DELETE FROM payments;
DELETE FROM subscriptions;
DELETE FROM billing_keys;
