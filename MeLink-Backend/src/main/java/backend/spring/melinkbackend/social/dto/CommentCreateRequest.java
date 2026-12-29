package backend.spring.melinkbackend.social.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// parentCommentId가 있으면 대댓글
public record CommentCreateRequest(
        @NotBlank @Size(max = 1000) String content,
        Long parentCommentId
) {
}