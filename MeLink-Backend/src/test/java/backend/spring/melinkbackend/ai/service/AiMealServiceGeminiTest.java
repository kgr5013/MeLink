package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// 진짜 Gemini를 한 번 호출해 번역 품질을 눈으로 확인한다.
@SpringBootTest
@Transactional
class AiMealServiceGeminiTest {

    @Autowired
    private AiMealService aiMealService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TEST-MEAL-004 메뉴의 베트남어 이름과 재료 설명을 만든다")
    void 급식_메뉴를_번역한다() {
        jdbcTemplate.update("INSERT INTO schools (school_code, office_code, school_name) "
                + "VALUES ('TEST-MEAL', 'J10', '테스트초등학교')");
        Long schoolId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbcTemplate.update("INSERT INTO school_meals (school_id, meal_date) VALUES (?, '2026-12-22')", schoolId);
        Long mealId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        for (String menu : List.of("달걀찜", "배추김치", "소고기미역국", "돈육불고기", "친환경쌀밥")) {
            jdbcTemplate.update("INSERT INTO meal_items (meal_id, menu_name_ko) VALUES (?, ?)", mealId, menu);
        }

        int count = aiMealService.translatePendingMenus();

        jdbcTemplate.queryForList("SELECT menu_name_ko, menu_name_vi, ingredient_description_ko, ingredient_description_vi "
                        + "FROM meal_items WHERE meal_id = ?", mealId)
                .forEach(System.out::println);
        assertThat(count).isGreaterThanOrEqualTo(5);
    }
}
