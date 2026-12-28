-- MySQL: 기존 학교·급식 스키마에서 children.allergy_codes_enc가 없는 경우에만 추가.
-- 공용 allergy_items에는 allergy_number 1~19와 allergy_name_ko, allergy_name_vi가 필요하다.
SET @allergy_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'children' AND column_name = 'allergy_codes_enc'
), 'SELECT 1', 'ALTER TABLE children ADD COLUMN allergy_codes_enc VARCHAR(512) NULL');
PREPARE add_allergy_column FROM @allergy_ddl;
EXECUTE add_allergy_column;
DEALLOCATE PREPARE add_allergy_column;

SELECT allergy_number, allergy_name_ko, allergy_name_vi FROM allergy_items ORDER BY allergy_number;
