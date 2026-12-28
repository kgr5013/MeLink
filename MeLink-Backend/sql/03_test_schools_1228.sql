-- 테스트용 학교 데이터 (나이스 동기화 없이 수동으로 넣는 더미 데이터)
-- 학교 팔로우 기능 테스트할 때 쓰려고 만든 것. 화성시 초등학교처럼 주소를 맞춰서,
-- 자녀 등록 화면(children.js, 화성시 필터)에서도 같이 보이게 했다.
USE melink;

INSERT INTO schools (school_code, office_code, school_name, school_type, address, region_code)
SELECT 'TEST-SCH-001', 'J10', '화성초등학교', '초등학교', '경기도 화성시 동탄대로 1', '화성시'
WHERE NOT EXISTS (SELECT 1 FROM schools WHERE school_code = 'TEST-SCH-001');

INSERT INTO schools (school_code, office_code, school_name, school_type, address, region_code)
SELECT 'TEST-SCH-002', 'J10', '동탄초등학교', '초등학교', '경기도 화성시 동탄순환대로 2', '화성시'
WHERE NOT EXISTS (SELECT 1 FROM schools WHERE school_code = 'TEST-SCH-002');

INSERT INTO schools (school_code, office_code, school_name, school_type, address, region_code)
SELECT 'TEST-SCH-003', 'J10', '향남초등학교', '초등학교', '경기도 화성시 향남읍 3', '화성시'
WHERE NOT EXISTS (SELECT 1 FROM schools WHERE school_code = 'TEST-SCH-003');
