package backend.spring.melinkbackend.feed.dto;

import java.time.LocalDate;

// 대표 학교의 오늘 급식 (메뉴 목록은 FeedMealItemResponse로 따로)
public record FeedMealResponse(
        Long mealId,
        String schoolName,
        LocalDate mealDate,
        String mealType,
        boolean noMeal
) {
}