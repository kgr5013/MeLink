DROP TABLE IF EXISTS subscription_plans;
CREATE TABLE subscription_plans (plan_id BIGINT PRIMARY KEY, price INT);
INSERT INTO subscription_plans VALUES (1, 4900);
CREATE TABLE subscriptions (member_id BIGINT, plan_id BIGINT, status VARCHAR(20), end_date TIMESTAMP);
CREATE TABLE schools (school_id BIGINT PRIMARY KEY, school_name VARCHAR(100), address VARCHAR(255), school_code VARCHAR(20));
INSERT INTO schools VALUES (1, '새봄초등학교', '경기도 화성시', 'A'),
                           (2, '별빛초등학교', '경기도 화성시', 'B'),
                           (3, '지역외초등학교', '경기도 수원시', 'C');
CREATE TABLE children (child_id BIGINT AUTO_INCREMENT PRIMARY KEY, member_id BIGINT, school_id BIGINT,
    child_name VARCHAR(50) NOT NULL, allergy_codes_enc VARCHAR(512), grade TINYINT, created_at TIMESTAMP NOT NULL, updated_at TIMESTAMP NOT NULL);
CREATE TABLE school_follows (follow_id BIGINT AUTO_INCREMENT PRIMARY KEY, member_id BIGINT, school_id BIGINT,
    is_representative BOOLEAN, UNIQUE(member_id, school_id));
