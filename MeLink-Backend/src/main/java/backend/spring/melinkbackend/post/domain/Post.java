package backend.spring.melinkbackend.post.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

// posts 테이블과 1:1
@Getter
@NoArgsConstructor
public class Post {

    private Long postId;
    private Long memberId;
    private Long schoolId;
    private String title;
    private String content;
    private Boolean isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Post(Long memberId, Long schoolId, String title, String content) {
        this.memberId = memberId;
        this.schoolId = schoolId;
        this.title = title;
        this.content = content;
    }

    public boolean isWrittenBy(Long memberId) {
        return this.memberId.equals(memberId);
    }
}