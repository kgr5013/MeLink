package backend.spring.melinkbackend.feed.dto;

import java.util.List;

// following=false 이면 화면에서 "학교를 팔로우해 보세요" 안내를 보여준다.
public record FeedPageResponse(
        boolean following,
        List<FeedItemResponse> items
) {
}