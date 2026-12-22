-- 선택한 MySQL 데이터베이스의 members 테이블 생성 후 한 번 실행
CREATE TABLE IF NOT EXISTS member_suspensions (
    suspension_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    admin_id BIGINT NOT NULL,
    reason VARCHAR(300) NOT NULL,
    suspended_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    released_at DATETIME,
    released_by BIGINT,
    FOREIGN KEY (member_id) REFERENCES members(member_id),
    FOREIGN KEY (admin_id) REFERENCES members(member_id),
    FOREIGN KEY (released_by) REFERENCES members(member_id)
);
