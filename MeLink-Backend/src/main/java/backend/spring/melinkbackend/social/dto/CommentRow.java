package backend.spring.melinkbackend.social.dto;

import java.time.LocalDateTime;

// 댓글 목록 쿼리 한 행 (Service에서 CommentResponse 트리로 묶는다)
public record CommentRow(
        Long commentId,
        Long parentCommentId,
        Long authorId,
        String authorNickname,
        String content,
        boolean deleted,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}