package backend.spring.melinkbackend.social.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

// comments 테이블과 1:1
@Getter
@NoArgsConstructor
public class Comment {

    private Long commentId;
    private Long postId;
    private Long memberId;
    private Long parentCommentId;
    private String content;
    private Boolean isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Comment(Long postId, Long memberId, Long parentCommentId, String content) {
        this.postId = postId;
        this.memberId = memberId;
        this.parentCommentId = parentCommentId;
        this.content = content;
    }

    public boolean isWrittenBy(Long memberId) {
        return this.memberId.equals(memberId);
    }

    public boolean isReply() {
        return parentCommentId != null;
    }
}