package backend.spring.melinkbackend.meal.dto;

import java.util.List;

// 메뉴 1개와 그 메뉴의 알레르기 목록 (재료 설명은 무료 회원이면 null)
public record MealItemResponse(
        Long mealItemId,
        String menuNameKo,
        String menuNameVi,
        String ingredientDescriptionKo,
        String ingredientDescriptionVi,
        List<MealAllergyResponse> allergies
) {}