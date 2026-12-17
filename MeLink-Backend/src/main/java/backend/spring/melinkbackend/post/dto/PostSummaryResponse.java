package backend.spring.melinkbackend.post.dto;

import java.time.LocalDateTime;

// 게시글 목록 한 줄
public record PostSummaryResponse(
        Long postId,
        Long schoolId,
        String schoolName,
        String title,
        Long authorId,
        String authorNickname,
        int likeCount,
        int commentCount,
        boolean liked,
        LocalDateTime createdAt
) {
}