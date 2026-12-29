-- MẹLink 물리 스키마 (물리 ERD v5 기준)
-- v3 (12/28): children 테이블에 child_name(자녀 이름) 컬럼 추가
-- v4 (12/28): 관리자 조치 이력 admin_moderation_actions 테이블 추가
--             유료 요금제 가격을 팀 확정 금액 4,500원으로 변경 (이미 4,900원으로 들어간 DB도 4,500원으로 맞춤)
-- v5 (12/29): notices 테이블에 source_type(데이터 수집 유형) 컬럼 추가
-- MySQL 8.0.13 이상 / InnoDB / utf8mb4
-- 여러 번 실행해도 기존 테이블과 데이터는 지워지지 않습니다.
--   · 테이블: 없을 때만 만듭니다(CREATE TABLE IF NOT EXISTS).
--   · 기초 데이터: 이미 있으면 새로 넣지 않습니다(알레르기 이름만 최신 값으로 갱신).
--   · 트리거: 매번 다시 만듭니다(트리거에는 데이터가 없음).
-- 주의: 이미 만든 테이블의 구조는 바뀌지 않습니다. 컬럼을 바꿀 때는 ALTER TABLE을 따로 실행하세요.
-- 주의: 맨 아래 트리거에 DELIMITER가 있으므로 MySQL Workbench나 mysql 콘솔에서 실행하세요.

CREATE DATABASE IF NOT EXISTS melink DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE melink;

CREATE TABLE IF NOT EXISTS members (
    member_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '회원 고유 ID',
    email VARCHAR(255) NOT NULL COMMENT '이메일',
    password_hash VARCHAR(255) NOT NULL COMMENT '비밀번호 해시',
    nickname VARCHAR(30) NOT NULL COMMENT '닉네임',
    language VARCHAR(10) NOT NULL COMMENT '사용 언어',
    role VARCHAR(20) NOT NULL COMMENT '권한',
    status VARCHAR(20) NOT NULL COMMENT '회원 상태',
    suspended_reason VARCHAR(255) NULL COMMENT '정지 사유',
    suspended_at DATETIME NULL COMMENT '정지 일시',
    email_verified BOOLEAN NOT NULL DEFAULT FALSE COMMENT '이메일 인증 여부',
    email_notification_enabled BOOLEAN NOT NULL DEFAULT FALSE COMMENT '이메일 알림 수신 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '가입 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (member_id),
    CONSTRAINT uq_members_email UNIQUE (email),
    CONSTRAINT uq_members_nickname UNIQUE (nickname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='회원 - 회원 계정 및 기본 정보';

CREATE TABLE IF NOT EXISTS email_verifications (
    verification_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '인증 ID',
    email VARCHAR(255) NOT NULL COMMENT '인증 대상 이메일',
    verification_code VARCHAR(255) NOT NULL COMMENT '인증 코드',
    verification_type VARCHAR(30) NOT NULL COMMENT '인증 유형',
    expires_at DATETIME NOT NULL COMMENT '만료 일시',
    verified_at DATETIME NULL COMMENT '인증 완료 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    PRIMARY KEY (verification_id),
    INDEX idx_email_verifications_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='이메일 인증 - 회원가입·비밀번호 재설정 이메일 인증';

CREATE TABLE IF NOT EXISTS refresh_tokens (
    token_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '토큰 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    refresh_token VARCHAR(500) NOT NULL COMMENT '리프레시 토큰',
    expires_at DATETIME NOT NULL COMMENT '만료 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    PRIMARY KEY (token_id),
    CONSTRAINT fk_refresh_tokens_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT uq_refresh_tokens_refresh_token UNIQUE (refresh_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='리프레시 토큰 - 로그인 상태 유지 토큰';

CREATE TABLE IF NOT EXISTS member_consents (
    consent_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '동의 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    consent_type VARCHAR(50) NOT NULL COMMENT '동의 유형',
    is_agreed BOOLEAN NOT NULL DEFAULT FALSE COMMENT '동의 여부',
    agreed_at DATETIME NULL COMMENT '동의 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    PRIMARY KEY (consent_id),
    CONSTRAINT fk_member_consents_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT uq_member_consents_member_id_consent_type UNIQUE (member_id, consent_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='회원 동의 - 이용약관·개인정보 동의 내역';

CREATE TABLE IF NOT EXISTS schools (
    school_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '학교 ID',
    school_code VARCHAR(30) NOT NULL COMMENT '학교 코드',
    office_code VARCHAR(10) NOT NULL COMMENT '교육청 코드',
    school_name VARCHAR(100) NOT NULL COMMENT '학교명',
    school_type VARCHAR(30) NULL COMMENT '학교 유형',
    address VARCHAR(255) NULL COMMENT '주소',
    region_code VARCHAR(30) NULL COMMENT '지역 코드',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (school_id),
    CONSTRAINT uq_schools_school_code UNIQUE (school_code),
    INDEX idx_schools_office_code (office_code),
    INDEX idx_schools_school_name (school_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='학교 - 학교 기본 정보';

CREATE TABLE IF NOT EXISTS children (
    child_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '자녀 ID',
    member_id BIGINT NOT NULL COMMENT '보호자 회원 ID',
    child_name VARCHAR(50) NULL COMMENT '자녀 이름',
    school_id BIGINT NOT NULL COMMENT '학교 ID',
    grade TINYINT UNSIGNED NOT NULL COMMENT '학년',
    allergy_codes_enc VARCHAR(500) NULL COMMENT '알레르기 번호 목록(암호화)',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (child_id),
    CONSTRAINT fk_children_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_children_school_id FOREIGN KEY (school_id) REFERENCES schools (school_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='자녀 - 회원이 등록한 자녀 및 재학 학교';

-- [v3 변경] 이미 만든 children 테이블에 child_name 컬럼 추가 (컬럼이 없을 때만 실행)
SET @child_name_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'children' AND COLUMN_NAME = 'child_name'
);
SET @add_child_name := IF(@child_name_exists = 0,
    'ALTER TABLE children ADD COLUMN child_name VARCHAR(50) NULL COMMENT ''자녀 이름'' AFTER member_id',
    'SELECT 1');
PREPARE stmt_add_child_name FROM @add_child_name;
EXECUTE stmt_add_child_name;
DEALLOCATE PREPARE stmt_add_child_name;

CREATE TABLE IF NOT EXISTS school_follows (
    follow_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '팔로우 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    school_id BIGINT NOT NULL COMMENT '학교 ID',
    is_representative BOOLEAN NOT NULL DEFAULT FALSE COMMENT '대표 학교 여부(회원당 1개)',
    followed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '팔로우 일시',
    PRIMARY KEY (follow_id),
    CONSTRAINT fk_school_follows_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_school_follows_school_id FOREIGN KEY (school_id) REFERENCES schools (school_id),
    CONSTRAINT uq_school_follows_member_id_school_id UNIQUE (member_id, school_id),
    -- 대표 학교는 회원당 1개: is_representative = TRUE인 행만 member_id가 들어가고, 나머지는 NULL이라 중복 검사에서 빠짐
    UNIQUE KEY uq_school_follows_representative ((CASE WHEN is_representative THEN member_id END))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='학교 팔로우 - 회원의 관심 학교 및 대표 학교';

CREATE TABLE IF NOT EXISTS allergy_items (
    allergy_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '알레르기 ID',
    allergy_number TINYINT UNSIGNED NOT NULL COMMENT '알레르기 번호',
    allergy_name_ko VARCHAR(100) NOT NULL COMMENT '알레르기명(한국어)',
    allergy_name_vi VARCHAR(150) NULL COMMENT '알레르기명(베트남어)',
    PRIMARY KEY (allergy_id),
    CONSTRAINT uq_allergy_items_allergy_number UNIQUE (allergy_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='알레르기 항목 - 급식 알레르기 기준 항목';

CREATE TABLE IF NOT EXISTS subscription_plans (
    plan_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '요금제 ID',
    plan_name VARCHAR(50) NOT NULL COMMENT '요금제명',
    price INT UNSIGNED NOT NULL COMMENT '가격',
    duration_days INT UNSIGNED NOT NULL COMMENT '구독 기간(일)',
    description VARCHAR(500) NULL COMMENT '요금제 설명',
    is_active BOOLEAN NOT NULL DEFAULT FALSE COMMENT '활성화 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    PRIMARY KEY (plan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='구독 요금제 - 무료·유료 구독 상품';

CREATE TABLE IF NOT EXISTS subscriptions (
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

CREATE TABLE IF NOT EXISTS payments (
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

CREATE TABLE IF NOT EXISTS notices (
    notice_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '공지 ID',
    external_id VARCHAR(100) NULL COMMENT '외부 수집 ID(중복 체크)',
    school_id BIGINT NOT NULL COMMENT '학교 ID',
    uploader_id BIGINT NULL COMMENT '업로드 회원 ID',
    notice_type VARCHAR(30) NOT NULL COMMENT '공지 유형',
    title VARCHAR(255) NOT NULL COMMENT '제목',
    category VARCHAR(30) NULL COMMENT '카테고리(신청·회신·동의·행사)',
    due_date DATETIME NULL COMMENT '마감 일시',
    is_reply_required BOOLEAN NOT NULL DEFAULT FALSE COMMENT '회신 필요 여부',
    source_type VARCHAR(20) NOT NULL DEFAULT 'API' COMMENT '데이터 수집 유형',
    source_url VARCHAR(1000) NULL COMMENT '원본 URL',
    original_text LONGTEXT NULL COMMENT '원문 텍스트',
    ocr_text LONGTEXT NULL COMMENT 'OCR 추출 텍스트',
    is_personal_info_removed BOOLEAN NOT NULL DEFAULT FALSE COMMENT '개인정보 제거 여부',
    visibility VARCHAR(30) NOT NULL COMMENT '공개 범위',
    processing_status VARCHAR(30) NOT NULL COMMENT '처리 상태',
    published_at DATETIME NULL COMMENT '게시 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (notice_id),
    CONSTRAINT uq_notices_external_id UNIQUE (external_id),
    CONSTRAINT fk_notices_school_id FOREIGN KEY (school_id) REFERENCES schools (school_id),
    CONSTRAINT fk_notices_uploader_id FOREIGN KEY (uploader_id) REFERENCES members (member_id) ON DELETE SET NULL,
    INDEX idx_notices_school_id_published_at (school_id, published_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='가정통신문 - 학교 가정통신문 및 알림장';

-- [v5 변경] 이미 만든 notices 테이블에 source_type 컬럼 추가 (컬럼이 없을 때만 실행)
SET @source_type_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notices' AND COLUMN_NAME = 'source_type'
);
SET @add_source_type := IF(@source_type_exists = 0,
    'ALTER TABLE notices ADD COLUMN source_type VARCHAR(20) NOT NULL DEFAULT ''API'' COMMENT ''데이터 수집 유형'' AFTER is_reply_required',
    'SELECT 1');
PREPARE stmt_add_source_type FROM @add_source_type;
EXECUTE stmt_add_source_type;
DEALLOCATE PREPARE stmt_add_source_type;

CREATE TABLE IF NOT EXISTS notice_ai_results (
    ai_result_id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'AI 결과 ID',
    notice_id BIGINT NOT NULL COMMENT '공지 ID',
    title_vi VARCHAR(255) NULL COMMENT '제목(베트남어)',
    summary_vi VARCHAR(1000) NULL COMMENT '한 줄 요약(베트남어)',
    content_vi LONGTEXT NULL COMMENT '정리문 전체(베트남어)',
    summary_ko VARCHAR(1000) NULL COMMENT '한 줄 요약(한국어)',
    content_ko LONGTEXT NULL COMMENT '정리문 전체(한국어)',
    translated_content LONGTEXT NULL COMMENT '원문 번역(베트남어)',
    analysis_data JSON NULL COMMENT '분석 데이터',
    processing_status VARCHAR(30) NOT NULL COMMENT '처리 상태',
    retry_count TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '재시도 횟수',
    error_message VARCHAR(500) NULL COMMENT '실패 사유',
    reviewed_by BIGINT NULL COMMENT '검수 관리자 ID',
    reviewed_at DATETIME NULL COMMENT '검수 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    PRIMARY KEY (ai_result_id),
    CONSTRAINT fk_notice_ai_results_notice_id FOREIGN KEY (notice_id) REFERENCES notices (notice_id) ON DELETE CASCADE,
    CONSTRAINT fk_notice_ai_results_reviewed_by FOREIGN KEY (reviewed_by) REFERENCES members (member_id) ON DELETE SET NULL,
    CONSTRAINT uq_notice_ai_results_notice_id UNIQUE (notice_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 분석 결과 - 공지 요약·번역·분석 결과';

CREATE TABLE IF NOT EXISTS tasks (
    task_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '할 일 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    notice_id BIGINT NULL COMMENT '관련 공지 ID',
    child_id BIGINT NULL COMMENT '관련 자녀 ID',
    task_title VARCHAR(255) NOT NULL COMMENT '할 일 제목(한국어)',
    task_title_vi VARCHAR(255) NULL COMMENT '할 일 제목(베트남어)',
    task_description TEXT NULL COMMENT '상세 내용',
    category VARCHAR(50) NULL COMMENT '분류',
    due_date DATETIME NULL COMMENT '마감 일시',
    is_reply_required BOOLEAN NOT NULL DEFAULT FALSE COMMENT '회신 필요 여부',
    is_completed BOOLEAN NOT NULL DEFAULT FALSE COMMENT '완료 여부',
    completed_at DATETIME NULL COMMENT '완료 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (task_id),
    CONSTRAINT fk_tasks_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_notice_id FOREIGN KEY (notice_id) REFERENCES notices (notice_id) ON DELETE SET NULL,
    CONSTRAINT fk_tasks_child_id FOREIGN KEY (child_id) REFERENCES children (child_id) ON DELETE SET NULL,
    INDEX idx_tasks_member_id_due_date (member_id, due_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='할 일 - 회원별 할 일·마감일·완료 상태';

CREATE TABLE IF NOT EXISTS school_meals (
    meal_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '급식 ID',
    school_id BIGINT NOT NULL COMMENT '학교 ID',
    meal_date DATE NOT NULL COMMENT '급식 날짜',
    meal_type VARCHAR(30) NOT NULL DEFAULT '중식' COMMENT '식사 유형',
    calories DECIMAL(8,2) NULL COMMENT '열량',
    menu_description TEXT NULL COMMENT '급식 설명',
    is_no_meal BOOLEAN NOT NULL DEFAULT FALSE COMMENT '급식 미실시 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (meal_id),
    CONSTRAINT fk_school_meals_school_id FOREIGN KEY (school_id) REFERENCES schools (school_id),
    CONSTRAINT uq_school_meals_school_id_meal_date_meal_type UNIQUE (school_id, meal_date, meal_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='학교 급식 - 학교·날짜별 급식 정보';

CREATE TABLE IF NOT EXISTS meal_items (
    meal_item_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '메뉴 항목 ID',
    meal_id BIGINT NOT NULL COMMENT '급식 ID',
    menu_name_ko VARCHAR(150) NOT NULL COMMENT '메뉴명(한국어)',
    menu_name_vi VARCHAR(150) NULL COMMENT '메뉴명(베트남어)',
    ingredient_description_ko TEXT NULL COMMENT '식재료 설명(한국어)',
    ingredient_description_vi TEXT NULL COMMENT '식재료 설명(베트남어)',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    PRIMARY KEY (meal_item_id),
    CONSTRAINT fk_meal_items_meal_id FOREIGN KEY (meal_id) REFERENCES school_meals (meal_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='급식 메뉴 - 개별 메뉴·번역·식재료 설명';

CREATE TABLE IF NOT EXISTS meal_item_allergies (
    meal_item_allergy_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '연결 ID',
    meal_item_id BIGINT NOT NULL COMMENT '메뉴 항목 ID',
    allergy_id BIGINT NOT NULL COMMENT '알레르기 ID',
    PRIMARY KEY (meal_item_allergy_id),
    CONSTRAINT fk_meal_item_allergies_meal_item_id FOREIGN KEY (meal_item_id) REFERENCES meal_items (meal_item_id) ON DELETE CASCADE,
    CONSTRAINT fk_meal_item_allergies_allergy_id FOREIGN KEY (allergy_id) REFERENCES allergy_items (allergy_id),
    CONSTRAINT uq_meal_item_allergies_meal_item_id_allergy_id UNIQUE (meal_item_id, allergy_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='메뉴 알레르기 - 메뉴별 알레르기 항목 연결';

CREATE TABLE IF NOT EXISTS posts (
    post_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '게시글 ID',
    member_id BIGINT NOT NULL COMMENT '작성 회원 ID',
    school_id BIGINT NOT NULL COMMENT '학교 ID',
    title VARCHAR(255) NOT NULL COMMENT '제목',
    content TEXT NOT NULL COMMENT '내용',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE COMMENT '삭제·숨김 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '작성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (post_id),
    CONSTRAINT fk_posts_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_posts_school_id FOREIGN KEY (school_id) REFERENCES schools (school_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='게시글 - 학교 학부모 간 정보 공유 게시글';

CREATE TABLE IF NOT EXISTS comments (
    comment_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '댓글 ID',
    post_id BIGINT NOT NULL COMMENT '게시글 ID',
    member_id BIGINT NOT NULL COMMENT '작성 회원 ID',
    parent_comment_id BIGINT NULL COMMENT '부모 댓글 ID',
    content TEXT NOT NULL COMMENT '내용',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE COMMENT '삭제·숨김 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '작성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (comment_id),
    CONSTRAINT fk_comments_post_id FOREIGN KEY (post_id) REFERENCES posts (post_id) ON DELETE CASCADE,
    CONSTRAINT fk_comments_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_comments_parent_comment_id FOREIGN KEY (parent_comment_id) REFERENCES comments (comment_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='댓글 - 게시글 댓글 및 대댓글';

CREATE TABLE IF NOT EXISTS post_likes (
    post_like_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '좋아요 ID',
    post_id BIGINT NOT NULL COMMENT '게시글 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록 일시',
    PRIMARY KEY (post_like_id),
    CONSTRAINT fk_post_likes_post_id FOREIGN KEY (post_id) REFERENCES posts (post_id) ON DELETE CASCADE,
    CONSTRAINT fk_post_likes_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT uq_post_likes_post_id_member_id UNIQUE (post_id, member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='좋아요 - 회원별 게시글 좋아요';

CREATE TABLE IF NOT EXISTS messages (
    message_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '쪽지 ID',
    school_id BIGINT NOT NULL COMMENT '학교 ID',
    sender_id BIGINT NOT NULL COMMENT '발신 회원 ID',
    receiver_id BIGINT NOT NULL COMMENT '수신 회원 ID',
    content TEXT NOT NULL COMMENT '내용',
    is_read BOOLEAN NOT NULL DEFAULT FALSE COMMENT '읽음 여부',
    read_at DATETIME NULL COMMENT '읽은 일시',
    sender_deleted BOOLEAN NOT NULL DEFAULT FALSE COMMENT '발신자 삭제 여부',
    receiver_deleted BOOLEAN NOT NULL DEFAULT FALSE COMMENT '수신자 삭제 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '발송 일시',
    PRIMARY KEY (message_id),
    CONSTRAINT fk_messages_school_id FOREIGN KEY (school_id) REFERENCES schools (school_id),
    CONSTRAINT fk_messages_sender_id FOREIGN KEY (sender_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_messages_receiver_id FOREIGN KEY (receiver_id) REFERENCES members (member_id) ON DELETE CASCADE,
    INDEX idx_messages_receiver_id_receiver_deleted (receiver_id, receiver_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='쪽지 - 같은 학교 학부모 간 1:1 쪽지';

CREATE TABLE IF NOT EXISTS notifications (
    notification_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '알림 ID',
    member_id BIGINT NOT NULL COMMENT '수신 회원 ID',
    notification_type VARCHAR(50) NOT NULL COMMENT '알림 유형',
    title VARCHAR(255) NOT NULL COMMENT '제목',
    content VARCHAR(1000) NULL COMMENT '내용',
    related_type VARCHAR(50) NULL COMMENT '관련 데이터 유형',
    related_id BIGINT NULL COMMENT '관련 데이터 ID',
    is_read BOOLEAN NOT NULL DEFAULT FALSE COMMENT '읽음 여부',
    email_sent BOOLEAN NOT NULL DEFAULT FALSE COMMENT '이메일 발송 여부',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    read_at DATETIME NULL COMMENT '읽은 일시',
    PRIMARY KEY (notification_id),
    CONSTRAINT fk_notifications_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    INDEX idx_notifications_member_id_is_read (member_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='알림 - 서비스 알림 및 이메일 발송 상태';

CREATE TABLE IF NOT EXISTS calendar_integrations (
    integration_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '연동 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    google_account_email VARCHAR(255) NULL COMMENT 'Google 계정 이메일',
    access_token TEXT NULL COMMENT '접근 토큰(암호화)',
    refresh_token TEXT NULL COMMENT '갱신 토큰(암호화)',
    token_expires_at DATETIME NULL COMMENT '토큰 만료 일시',
    calendar_id VARCHAR(255) NULL COMMENT 'Google Calendar ID',
    sync_enabled BOOLEAN NOT NULL DEFAULT FALSE COMMENT '동기화 활성화 여부',
    connected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '연동 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (integration_id),
    CONSTRAINT uq_calendar_integrations_member_id UNIQUE (member_id),
    CONSTRAINT fk_calendar_integrations_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='캘린더 연동 - 회원 Google Calendar 연동 정보';

CREATE TABLE IF NOT EXISTS calendar_events (
    event_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '일정 ID',
    member_id BIGINT NOT NULL COMMENT '회원 ID',
    task_id BIGINT NULL COMMENT '관련 할 일 ID',
    integration_id BIGINT NULL COMMENT '캘린더 연동 ID',
    event_title VARCHAR(255) NOT NULL COMMENT '일정 제목',
    event_description TEXT NULL COMMENT '일정 설명',
    start_at DATETIME NOT NULL COMMENT '시작 일시',
    end_at DATETIME NULL COMMENT '종료 일시',
    google_event_id VARCHAR(255) NULL COMMENT 'Google 일정 ID',
    sync_status VARCHAR(30) NOT NULL COMMENT '동기화 상태',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    PRIMARY KEY (event_id),
    CONSTRAINT fk_calendar_events_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_calendar_events_task_id FOREIGN KEY (task_id) REFERENCES tasks (task_id) ON DELETE SET NULL,
    CONSTRAINT fk_calendar_events_integration_id FOREIGN KEY (integration_id) REFERENCES calendar_integrations (integration_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='캘린더 일정 - 내부 캘린더·Google Calendar 동기화 일정';

CREATE TABLE IF NOT EXISTS reports (
    report_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '신고 ID',
    reporter_id BIGINT NOT NULL COMMENT '신고 회원 ID',
    target_type VARCHAR(30) NOT NULL COMMENT '신고 대상 유형',
    target_id BIGINT NOT NULL COMMENT '신고 대상 ID',
    report_reason VARCHAR(100) NOT NULL COMMENT '신고 사유',
    report_content TEXT NULL COMMENT '상세 내용',
    status VARCHAR(30) NOT NULL COMMENT '처리 상태',
    processed_by BIGINT NULL COMMENT '처리 관리자 ID',
    processed_at DATETIME NULL COMMENT '처리 일시',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '접수 일시',
    PRIMARY KEY (report_id),
    CONSTRAINT fk_reports_reporter_id FOREIGN KEY (reporter_id) REFERENCES members (member_id),
    CONSTRAINT fk_reports_processed_by FOREIGN KEY (processed_by) REFERENCES members (member_id) ON DELETE SET NULL,
    CONSTRAINT uq_reports_reporter_id_target UNIQUE (reporter_id, target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='신고 - 서비스 콘텐츠 신고 정보';

CREATE TABLE IF NOT EXISTS admin_reviews (
    review_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '검수 ID',
    admin_id BIGINT NOT NULL COMMENT '관리자 회원 ID',
    target_type VARCHAR(30) NOT NULL COMMENT '검수 대상 유형',
    target_id BIGINT NOT NULL COMMENT '검수 대상 ID',
    original_content LONGTEXT NULL COMMENT '검수 전 내용',
    revised_content LONGTEXT NULL COMMENT '수정 후 내용',
    review_type VARCHAR(30) NOT NULL COMMENT '검수 유형',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '검수 일시',
    PRIMARY KEY (review_id),
    CONSTRAINT fk_admin_reviews_admin_id FOREIGN KEY (admin_id) REFERENCES members (member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='관리자 검수 - AI 처리 공지·콘텐츠 검수 및 수정 이력';

CREATE TABLE IF NOT EXISTS member_suspensions (
    suspension_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '정지 이력 ID',
    member_id BIGINT NOT NULL COMMENT '정지된 회원 ID',
    admin_id BIGINT NULL COMMENT '처리 관리자 ID',
    reason VARCHAR(255) NOT NULL COMMENT '정지 사유',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '정지 일시',
    released_at DATETIME NULL COMMENT '해제 일시(정지 중이면 NULL)',
    released_by BIGINT NULL COMMENT '해제 관리자 ID',
    PRIMARY KEY (suspension_id),
    CONSTRAINT fk_member_suspensions_member_id FOREIGN KEY (member_id) REFERENCES members (member_id) ON DELETE CASCADE,
    CONSTRAINT fk_member_suspensions_admin_id FOREIGN KEY (admin_id) REFERENCES members (member_id) ON DELETE SET NULL,
    CONSTRAINT fk_member_suspensions_released_by FOREIGN KEY (released_by) REFERENCES members (member_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='회원 정지 이력 - 관리자의 회원 정지 기록';

CREATE TABLE IF NOT EXISTS admin_moderation_actions (
    action_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '조치 ID',
    admin_id BIGINT NULL COMMENT '처리 관리자 ID',
    target_type VARCHAR(30) NOT NULL COMMENT '조치 대상 유형(POST, COMMENT, MESSAGE, NOTICE, MEAL_ITEM)',
    target_id BIGINT NOT NULL COMMENT '조치 대상 ID',
    report_id BIGINT NULL COMMENT '관련 신고 ID(검수는 NULL)',
    action_type VARCHAR(30) NOT NULL COMMENT '조치 유형',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '조치 일시',
    PRIMARY KEY (action_id),
    CONSTRAINT fk_admin_moderation_actions_admin_id FOREIGN KEY (admin_id) REFERENCES members (member_id) ON DELETE SET NULL,
    CONSTRAINT fk_admin_moderation_actions_report_id FOREIGN KEY (report_id) REFERENCES reports (report_id) ON DELETE SET NULL,
    INDEX idx_admin_moderation_actions_target (target_type, target_id, action_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='관리자 조치 이력 - 검수·숨김·신고 처리 기록';

-- ============================================================
-- 기초 데이터
-- ============================================================

-- 급식 알레르기 표시 기준 19종 (나이스 알레르기 번호와 같음)
-- 지역마다 부르는 말이 다른 항목은 두 표현을 함께 적음 (예: 북부 lạc / 남부 đậu phộng)
INSERT INTO allergy_items (allergy_number, allergy_name_ko, allergy_name_vi) VALUES
(1, '난류', 'Trứng (trứng gia cầm)'),
(2, '우유', 'Sữa bò'),
(3, '메밀', 'Kiều mạch'),
(4, '땅콩', 'Đậu phộng (lạc)'),
(5, '대두', 'Đậu nành'),
(6, '밀', 'Lúa mì'),
(7, '고등어', 'Cá thu'),
(8, '게', 'Cua'),
(9, '새우', 'Tôm'),
(10, '돼지고기', 'Thịt lợn (thịt heo)'),
(11, '복숭아', 'Đào'),
(12, '토마토', 'Cà chua'),
(13, '아황산류', 'Sulfit (chất bảo quản)'),
(14, '호두', 'Quả óc chó'),
(15, '닭고기', 'Thịt gà'),
(16, '쇠고기', 'Thịt bò'),
(17, '오징어', 'Mực'),
(18, '조개류(굴, 전복, 홍합 포함)', 'Các loại sò, ốc (gồm hàu, bào ngư, vẹm)'),
(19, '잣', 'Hạt thông')
AS new_row
ON DUPLICATE KEY UPDATE
    allergy_name_ko = new_row.allergy_name_ko,
    allergy_name_vi = new_row.allergy_name_vi;

-- 요금제: 무료(기간 제한 없음 = 0일), 유료 월 구독(30일, 월 4,500원)
INSERT INTO subscription_plans (plan_name, price, duration_days, description, is_active)
SELECT 'FREE', 0, 0, '무료: 자녀 1명, 대표 학교 1곳 팔로우, 게시판·쪽지 이용', TRUE
WHERE NOT EXISTS (SELECT 1 FROM subscription_plans WHERE plan_name = 'FREE');

INSERT INTO subscription_plans (plan_name, price, duration_days, description, is_active)
SELECT 'PREMIUM_MONTHLY', 4500, 30, '유료(월 4,500원): 자녀 여러 명, 자녀 학교 자동 팔로우, 가정통신문 정리문 전체·마감 알림', TRUE
WHERE NOT EXISTS (SELECT 1 FROM subscription_plans WHERE plan_name = 'PREMIUM_MONTHLY');

-- 예전 시드(4,900원)로 이미 들어간 요금제를 4,500원으로 맞춤 (이미 4,500원이면 바뀌는 것 없음)
UPDATE subscription_plans
SET price = 4500,
    description = '유료(월 4,500원): 자녀 여러 명, 자녀 학교 자동 팔로우, 가정통신문 정리문 전체·마감 알림'
WHERE plan_name = 'PREMIUM_MONTHLY' AND price <> 4500;

-- ============================================================
-- 트리거: 무료 회원은 자녀 1명까지
-- 유료 회원 = 유료 요금제(price > 0) 구독이 status = 'ACTIVE'이고 end_date가 아직 지나지 않은 회원
-- (구독을 해지해도 end_date까지는 status를 'ACTIVE'로 두는 것을 전제로 함)
-- 막힐 때 오류: SQLSTATE 45000, 메시지 'FREE_MEMBER_CHILD_LIMIT'
-- ============================================================
DROP TRIGGER IF EXISTS trg_children_free_limit;

DELIMITER $$
CREATE TRIGGER trg_children_free_limit
BEFORE INSERT ON children
FOR EACH ROW
BEGIN
    IF (SELECT COUNT(*) FROM children WHERE member_id = NEW.member_id) >= 1
       AND NOT EXISTS (
           SELECT 1
           FROM subscriptions s
           JOIN subscription_plans p ON p.plan_id = s.plan_id
           WHERE s.member_id = NEW.member_id
             AND s.status = 'ACTIVE'
             AND s.end_date > NOW()
             AND p.price > 0
       ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'FREE_MEMBER_CHILD_LIMIT';
    END IF;
END$$
DELIMITER ;
