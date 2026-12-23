package backend.spring.melinkbackend.feed.dto;

// 오른쪽 "내 팔로우 학교" 한 줄
public record FeedSchoolResponse(
        Long schoolId,
        String schoolName,
        boolean representative,
        int followerCount
) {
}