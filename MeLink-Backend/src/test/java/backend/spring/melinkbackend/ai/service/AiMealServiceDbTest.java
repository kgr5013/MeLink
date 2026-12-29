package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.spring.melinkbackend.ai.client.GeminiClient;
import backend.spring.melinkbackend.ai.dto.MealDescriptionResponse;
import backend.spring.melinkbackend.ai.dto.MealMenu;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

// Gemini는 가짜로 바꾸고 저장 로직만 확인한다. 테스트가 끝나면 데이터는 되돌려진다.
@SpringBootTest
@Transactional
class AiMealServiceDbTest {

    @Autowired
    private AiMealService aiMealService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private GeminiClient geminiClient;

    private Long mealId;

    @BeforeEach
    void setUp() {
        Long schoolId = insert("INSERT INTO schools (school_code, office_code, school_name) "
                + "VALUES ('TEST-MEAL', 'J10', '테스트초등학교')");
        mealId = insert("INSERT INTO school_meals (school_id, meal_date) VALUES (?, '2026-12-22')", schoolId);
    }

    @Test
    @DisplayName("TEST-MEAL-003 이름이 같은 메뉴를 한 번에 베트남어로 채운다")
    void 이름이_같은_메뉴를_한_번에_채운다() {
        Long first = insertMenu("테스트달걀찜", null);
        Long second = insertMenu("테스트달걀찜", null);
        given(geminiClient.ask(anyString(), anyString(), eq(MealDescriptionResponse.class)))
                .willReturn(new MealDescriptionResponse(List.of(
                        new MealMenu("테스트달걀찜", "Trứng hấp", "보통 달걀과 파가 들어가요.", "Thường có trứng và hành lá."))));

        int count = aiMealService.translatePendingMenus();

        assertThat(count).isEqualTo(2);
        assertThat(findNameVi(first)).isEqualTo("Trứng hấp");
        assertThat(findNameVi(second)).isEqualTo("Trứng hấp");
        assertThat(findDescriptionKo(first)).isEqualTo("보통 달걀과 파가 들어가요.");
    }

    @Test
    @DisplayName("TEST-MEAL-015 이미 번역한 메뉴는 AI를 부르지 않고 복사한다")
    void 이미_번역한_메뉴는_AI를_부르지_않고_복사한다() {
        Long known = insertMenu("테스트김치", "Kim chi");
        jdbcTemplate.update("UPDATE meal_items SET ingredient_description_ko = ? WHERE meal_item_id = ?",
                "보통 배추와 고춧가루가 들어가요.", known);
        Long newMenu = insertMenu("테스트김치", null);

        aiMealService.translatePendingMenus();

        assertThat(findNameVi(newMenu)).isEqualTo("Kim chi");
        assertThat(findDescriptionKo(newMenu)).isEqualTo("보통 배추와 고춧가루가 들어가요.");
        verify(geminiClient, never()).ask(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("TEST-MEAL-016 번역이 비어 있으면 저장하지 않는다")
    void 번역이_비어_있으면_저장하지_않는다() {
        Long menu = insertMenu("테스트쌀밥", null);
        given(geminiClient.ask(anyString(), anyString(), eq(MealDescriptionResponse.class)))
                .willReturn(new MealDescriptionResponse(List.of(new MealMenu("테스트쌀밥", " ", null, null))));

        int count = aiMealService.translatePendingMenus();

        assertThat(count).isZero();
        assertThat(findNameVi(menu)).isNull(); // 다음 실행 때 다시 시도한다
    }

    private Long insertMenu(String nameKo, String nameVi) {
        return insert("INSERT INTO meal_items (meal_id, menu_name_ko, menu_name_vi) VALUES (?, ?, ?)",
                mealId, nameKo, nameVi);
    }

    private Long insert(String sql, Object... args) {
        jdbcTemplate.update(sql, args);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private String findDescriptionKo(Long mealItemId) {
        return jdbcTemplate.queryForObject(
                "SELECT ingredient_description_ko FROM meal_items WHERE meal_item_id = ?", String.class, mealItemId);
    }

    private String findNameVi(Long mealItemId) {
        return jdbcTemplate.queryForObject(
                "SELECT menu_name_vi FROM meal_items WHERE meal_item_id = ?", String.class, mealItemId);
    }
}
