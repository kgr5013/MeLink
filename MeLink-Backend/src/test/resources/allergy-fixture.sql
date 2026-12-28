DROP TABLE IF EXISTS allergy_items;
CREATE TABLE allergy_items (allergy_number INT PRIMARY KEY, allergy_name_ko VARCHAR(100), allergy_name_vi VARCHAR(150));
INSERT INTO allergy_items SELECT X, CONCAT('테스트 식품 ', X), CONCAT('Thực phẩm ', X) FROM SYSTEM_RANGE(1,19);
