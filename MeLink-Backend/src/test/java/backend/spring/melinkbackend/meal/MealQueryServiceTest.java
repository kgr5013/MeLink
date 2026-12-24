package backend.spring.melinkbackend.meal;

import backend.spring.melinkbackend.meal.dto.MealAllergyResponse;
import backend.spring.melinkbackend.meal.dto.MealDayResponse;
import backend.spring.melinkbackend.meal.dto.MealItemResponse;
import backend.spring.melinkbackend.meal.service.MealQueryService;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

@Disabled("수동 실행용: 내 DB에 저장된 급식 데이터로 확인")
@SpringBootTest
class MealQueryServiceTest {

    @Autowired
    MealQueryService mealQueryService;

    @Test
    void getMealsWithAllergyNamesInKoreanAndVietnamese() {
        List<MealDayResponse> days = mealQueryService.getMeals(
                9003L, LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 2));

        for (int i = 0; i < days.size(); i++) {
            MealDayResponse day = days.get(i);
            System.out.println("== " + day.mealDate() + " " + day.mealType() + " " + day.calories() + "kcal");

            for (int j = 0; j < day.items().size(); j++) {
                MealItemResponse item = day.items().get(j);
                System.out.println("  - " + item.menuNameKo());

                for (int k = 0; k < item.allergies().size(); k++) {
                    MealAllergyResponse a = item.allergies().get(k);
                    System.out.println("      " + a.number() + ". " + a.nameKo() + " / " + a.nameVi());
                }
            }
        }
    }
}