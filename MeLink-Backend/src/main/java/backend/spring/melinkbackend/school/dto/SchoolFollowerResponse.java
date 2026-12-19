package backend.spring.melinkbackend.school.dto;

import java.time.LocalDateTime;

// 학교 상세(SCR-11) 팔로워 목록: 닉네임만 노출하고 이메일 등 개인정보는 내보내지 않는다.
public record SchoolFollowerResponse(
        Long memberId,
        String nickname,
        LocalDateTime followedAt
) {
}