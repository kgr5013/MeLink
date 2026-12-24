package backend.spring.melinkbackend.feed.dto;

// 급식 메뉴 한 줄. allergyNumbers 예: "1,5,6" (없으면 null)
public record FeedMealItemResponse(
        String menuNameKo,
        String menuNameVi,
        String allergyNumbers
) {
}