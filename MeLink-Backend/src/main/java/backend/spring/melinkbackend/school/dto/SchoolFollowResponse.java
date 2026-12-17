package backend.spring.melinkbackend.school.dto;

import java.time.LocalDateTime;

// 내 팔로우 학교 목록 응답
public record SchoolFollowResponse(
        Long schoolId,
        String schoolName,
        String address,
        boolean representative,
        LocalDateTime followedAt
) {
}