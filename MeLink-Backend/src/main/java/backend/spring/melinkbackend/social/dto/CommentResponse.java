package backend.spring.melinkbackend.social.dto;

import java.time.LocalDateTime;
import java.util.List;

// 댓글과 그 아래 대댓글. 삭제된 댓글은 content가 null이고 deleted가 true (화면에 "삭제된 댓글입니다" 표시).
public record CommentResponse(
        Long commentId,
        Long authorId,
        String authorNickname,
        String content,
        boolean deleted,
        boolean mine,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<CommentResponse> replies
) {
}