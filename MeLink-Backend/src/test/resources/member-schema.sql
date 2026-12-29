-- MemberFlowTest 전용 인메모리 H2 스키마
DROP TABLE IF EXISTS calendar_events;
DROP TABLE IF EXISTS calendar_integrations;
DROP TABLE IF EXISTS admin_moderation_actions;
DROP TABLE IF EXISTS reports;
DROP TABLE IF EXISTS member_suspensions;
DROP TABLE IF EXISTS children;
DROP TABLE IF EXISTS schools;
DROP TABLE IF EXISTS school_follows;
DROP TABLE IF EXISTS subscriptions;
DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS member_consents;
DROP TABLE IF EXISTS email_verifications;
DROP TABLE IF EXISTS members;
CREATE TABLE members (
    member_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    nickname VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    language VARCHAR(10), role VARCHAR(20), status VARCHAR(20),
    email_verified BOOLEAN, email_notification_enabled BOOLEAN, created_at DATETIME, updated_at DATETIME
);
CREATE TABLE member_consents (
    consent_id BIGINT AUTO_INCREMENT PRIMARY KEY, member_id BIGINT REFERENCES members(member_id),
    consent_type VARCHAR(50), is_agreed BOOLEAN, agreed_at DATETIME, created_at DATETIME
);
CREATE TABLE email_verifications (
    verification_id BIGINT AUTO_INCREMENT PRIMARY KEY, email VARCHAR(255), verification_type VARCHAR(30),
    verification_code VARCHAR(255), expires_at DATETIME, verified_at DATETIME, created_at DATETIME
);
CREATE TABLE refresh_tokens (
    token_id BIGINT AUTO_INCREMENT PRIMARY KEY, member_id BIGINT REFERENCES members(member_id),
    refresh_token VARCHAR(500) UNIQUE, expires_at DATETIME, created_at DATETIME
);
