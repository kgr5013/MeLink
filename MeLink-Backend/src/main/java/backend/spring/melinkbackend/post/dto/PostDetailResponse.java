package backend.spring.melinkbackend.post.dto;

import java.time.LocalDateTime;

// 게시글 상세. mine이 true면 화면에 수정·삭제 메뉴를 보여준다.
public record PostDetailResponse(
        Long postId,
        Long schoolId,
        String schoolName,
        String title,
        String content,
        Long authorId,
        String authorNickname,
        int likeCount,
        int commentCount,
        boolean liked,
        boolean mine,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}