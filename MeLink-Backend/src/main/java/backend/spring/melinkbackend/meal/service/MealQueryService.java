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

    // 학교·기간 급식 조회: 평평한 여러 줄을 "날짜 → 메뉴 → 알레르기" 구조로 묶음
    @Transactional(readOnly = true)
    public List<MealDayResponse> getMeals(Long schoolId, LocalDate from, LocalDate to) {
        List<MealMenuAllergyRow> rows = mealQueryMapper.findMealsWithAllergies(schoolId, from, to);

        // 순서를 유지하려고 LinkedHashMap 사용 (meal_id, meal_item_id로 중복 묶기)
        Map<Long, MealDayResponse> days = new LinkedHashMap<>();
        Map<Long, MealItemResponse> items = new LinkedHashMap<>();

        for (int i = 0; i < rows.size(); i++) {
            MealMenuAllergyRow row = rows.get(i);

            // 1) 처음 보는 급식(날짜)이면 새로 만들기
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

            // 메뉴가 없는 급식(급식 없는 날 등)은 여기서 끝
            if (row.getMealItemId() == null) {
                continue;
            }

            // 2) 처음 보는 메뉴면 새로 만들어서 그날 급식에 추가
            MealItemResponse item = items.get(row.getMealItemId());
            if (item == null) {
                item = new MealItemResponse(
                        row.getMealItemId(),
                        row.getMenuNameKo(),
                        row.getMenuNameVi(),
                        new ArrayList<>());
                items.put(row.getMealItemId(), item);
                day.items().add(item);
            }

            // 3) 알레르기가 있으면 메뉴에 추가 (번호 → 한·베 이름)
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