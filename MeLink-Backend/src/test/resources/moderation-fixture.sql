DROP TABLE IF EXISTS comments;
DROP TABLE IF EXISTS posts;
DROP TABLE IF EXISTS messages;
DROP TABLE IF EXISTS notice_ai_results;
DROP TABLE IF EXISTS notices;
CREATE TABLE notices (notice_id BIGINT PRIMARY KEY, title VARCHAR(100), original_text TEXT);
INSERT INTO notices VALUES (1,'공지','원문');
DROP TABLE IF EXISTS meal_items;
CREATE TABLE schools (school_id BIGINT PRIMARY KEY, school_name VARCHAR(80));
CREATE TABLE posts (post_id BIGINT PRIMARY KEY, school_id BIGINT, member_id BIGINT, title VARCHAR(255),
    content TEXT, is_deleted BOOLEAN DEFAULT FALSE, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP);
CREATE TABLE comments (comment_id BIGINT PRIMARY KEY, post_id BIGINT, member_id BIGINT, parent_comment_id BIGINT,
    content TEXT, is_deleted BOOLEAN DEFAULT FALSE, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP);
CREATE TABLE messages (message_id BIGINT PRIMARY KEY, content TEXT, sender_deleted BOOLEAN DEFAULT FALSE,
    receiver_deleted BOOLEAN DEFAULT FALSE, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE notice_ai_results (ai_result_id BIGINT PRIMARY KEY, notice_id BIGINT, summary_ko TEXT, summary_vi TEXT, content_ko TEXT, content_vi TEXT);
CREATE TABLE meal_items (meal_item_id BIGINT PRIMARY KEY, menu_name_ko TEXT, menu_name_vi TEXT, ingredient_description_vi TEXT);
INSERT INTO schools VALUES (1,'한빛초등학교'),(2,'새봄초등학교');
INSERT INTO posts (post_id,school_id,member_id,title,content) VALUES
    (1,1,1,'학교 소식','안내문'),(2,2,1,'중고 판매','광고 본문');
INSERT INTO comments (comment_id,post_id,member_id,parent_comment_id,content) VALUES
    (1,1,1,NULL,'댓글 본문'),(2,1,1,1,'답글');
INSERT INTO messages (message_id,content) VALUES (1,'쪽지 원문');
INSERT INTO notice_ai_results VALUES (42,1,'정리 원문',NULL,NULL,NULL);
INSERT INTO meal_items VALUES (1,'밥','Cơm',NULL);
ALTER TABLE meal_items ADD ingredient_description_ko TEXT;
ALTER TABLE notice_ai_results ADD title_vi VARCHAR(255);
ALTER TABLE notice_ai_results ADD reviewed_by BIGINT;
ALTER TABLE notice_ai_results ADD reviewed_at TIMESTAMP;
INSERT INTO reports (reporter_id,target_type,target_id,report_reason,report_content) VALUES
    (1,'COMMENT',1,'비방','확인 요청'),(1,'POST',2,'광고',NULL),(1,'MESSAGE',1,'스팸',NULL),
    (1,'NOTICE',1,'요약 오류',NULL),(1,'MEAL_ITEM',1,'메뉴 오류',NULL),(1,'POST',99,'삭제된 글',NULL);
