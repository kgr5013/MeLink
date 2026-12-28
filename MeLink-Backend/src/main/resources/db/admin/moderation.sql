-- members 생성 후 실행. 기존 reports 테이블 및 신고 데이터는 수정하지 않는다.
CREATE TABLE IF NOT EXISTS reports (
    report_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporter_id BIGINT NOT NULL,
    target_type VARCHAR(30) NOT NULL,
    target_id BIGINT NOT NULL,
    report_reason VARCHAR(100) NOT NULL,
    report_content TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    processed_by BIGINT,
    processed_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES members(member_id),
    FOREIGN KEY (processed_by) REFERENCES members(member_id)
);

CREATE TABLE IF NOT EXISTS admin_moderation_actions (
    action_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id BIGINT NOT NULL,
    target_type VARCHAR(30) NOT NULL,
    target_id BIGINT NOT NULL,
    report_id BIGINT,
    action_type VARCHAR(20) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (admin_id) REFERENCES members(member_id),
    FOREIGN KEY (report_id) REFERENCES reports(report_id)
);
