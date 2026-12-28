package backend.spring.melinkbackend.meal.service;

import backend.spring.melinkbackend.meal.dto.MealAllergyResponse;
import backend.spring.melinkbackend.meal.dto.MealDayResponse;
import backend.spring.melinkbackend.meal.dto.MealItemResponse;
import backend.spring.melinkbackend.meal.dto.MealMenuAllergyRow;
import backend.spring.melinkbackend.meal.mapper.MealQueryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MealQueryService {

    private final MealQueryMapper mealQueryMapper;

    // 재료 설명 없이 조회
    @Transactional(readOnly = true)
    public List<MealDayResponse> getMeals(Long schoolId, LocalDate from, LocalDate to) {
        return getMeals(schoolId, from, to, false);
    }

    // includeIngredients가 false면 재료 설명(유료)을 응답에서 뺌
    @Transactional(readOnly = true)
    public List<MealDayResponse> getMeals(Long schoolId, LocalDate from, LocalDate to, boolean includeIngredients) {
        List<MealMenuAllergyRow> rows = mealQueryMapper.findMealsWithAllergies(schoolId, from, to);

        Map<Long, MealDayResponse> days = new LinkedHashMap<>();
        Map<Long, MealItemResponse> items = new LinkedHashMap<>();

        for (int i = 0; i < rows.size(); i++) {
            MealMenuAllergyRow row = rows.get(i);

            MealDayResponse day = days.get(row.getMealId());
            if (day == null) {
                day = new MealDayResponse(
                        row.getMealId(),
                        row.getMealDate(),
                        row.getMealType(),
                        row.getCalories(),
                        Boolean.TRUE.equals(row.getNoMeal()),
                        new ArrayList<>());
                days.put(row.getMealId(), day);
            }

            if (row.getMealItemId() == null) {
                continue;
            }

            MealItemResponse item = items.get(row.getMealItemId());
            if (item == null) {
                item = new MealItemResponse(
                        row.getMealItemId(),
                        row.getMenuNameKo(),
                        row.getMenuNameVi(),
                        includeIngredients ? row.getIngredientDescriptionKo() : null,
                        includeIngredients ? row.getIngredientDescriptionVi() : null,
                        new ArrayList<>());
                items.put(row.getMealItemId(), item);
                day.items().add(item);
            }

            if (row.getAllergyNumber() != null) {
                item.allergies().add(new MealAllergyResponse(
                        row.getAllergyNumber(),
                        row.getAllergyNameKo(),
                        row.getAllergyNameVi()));
            }
        }
        return new ArrayList<>(days.values());
    }
}