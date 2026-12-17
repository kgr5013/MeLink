package backend.spring.melinkbackend.social.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

// post_likes 테이블과 1:1
@Getter
@NoArgsConstructor
public class PostLike {

    private Long postLikeId;
    private Long postId;
    private Long memberId;
    private LocalDateTime createdAt;
}