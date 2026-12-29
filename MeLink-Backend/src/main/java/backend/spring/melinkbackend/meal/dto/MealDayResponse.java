package backend.spring.melinkbackend.meal.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// 하루 급식 1끼와 메뉴 목록
public record MealDayResponse(
        Long mealId,
        LocalDate mealDate,
        String mealType,
        BigDecimal calories,
        boolean noMeal,
        List<MealItemResponse> items
) {}