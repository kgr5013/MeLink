package backend.spring.melinkbackend.feed.dto;

import java.util.List;

// 피드 화면의 상단 할 일 카드 + 오른쪽 사이드 영역을 한 번에 내려준다.
public record FeedSideResponse(
        List<FeedTaskResponse> urgentTasks,
        FeedMealResponse todayMeal,               // 오늘 급식이 없으면 null
        List<FeedMealItemResponse> todayMealItems,
        List<FeedSchoolResponse> schools,
        boolean premium
) {
}