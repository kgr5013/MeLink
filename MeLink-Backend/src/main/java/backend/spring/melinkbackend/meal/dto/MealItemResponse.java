package backend.spring.melinkbackend.meal.dto;

import java.util.List;

// 메뉴 1개와 그 메뉴의 알레르기 목록
public record MealItemResponse(
        Long mealItemId,
        String menuNameKo,
        String menuNameVi,
        List<MealAllergyResponse> allergies
) {}