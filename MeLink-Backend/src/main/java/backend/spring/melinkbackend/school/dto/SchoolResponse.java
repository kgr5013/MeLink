package backend.spring.melinkbackend.school.dto;

// 학교 검색·상세 응답
public record SchoolResponse(
        Long schoolId,
        String schoolCode,
        String schoolName,
        String address,
        int followerCount,
        boolean followed
) {
}