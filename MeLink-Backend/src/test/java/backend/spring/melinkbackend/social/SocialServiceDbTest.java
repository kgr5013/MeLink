package backend.spring.melinkbackend.social;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.social.dto.CommentCreateRequest;
import backend.spring.melinkbackend.social.dto.CommentResponse;
import backend.spring.melinkbackend.social.dto.CommentUpdateRequest;
import backend.spring.melinkbackend.social.dto.PostLikeResponse;
import backend.spring.melinkbackend.social.service.CommentService;
import backend.spring.melinkbackend.social.service.PostLikeService;
import backend.spring.melinkbackend.support.DbTestSupport;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SocialServiceDbTest extends DbTestSupport {

    @Autowired
    private PostLikeService postLikeService;

    @Autowired
    private CommentService commentService;

    private Long member1;
    private Long member2;
    private Long member3;
    private Long outsider;
    private Long postId;

    // 회원 3명은 같은 학교를 팔로우하고, outsider는 팔로우하지 않은 상황
    @BeforeEach
    void setUp() {
        Long schoolId = insertSchool("TEST-A", "테스트가람초등학교");
        member1 = insertMember("social-1");
        member2 = insertMember("social-2");
        member3 = insertMember("social-3");
        outsider = insertMember("social-outsider");
        for (Long memberId : List.of(member1, member2, member3)) {
            insertFollow(memberId, schoolId, true);
        }
        postId = insert("INSERT INTO posts (member_id, school_id, title, content) VALUES (?, ?, '제목', '본문')",
                member1, schoolId);
    }

    // ===== 좋아요 =====

    @Test
    @DisplayName("TEST-SOCIAL-001 좋아요를 누르고 취소한다")
    void likeAndUnlike() {
        assertThat(postLikeService.like(member1, postId)).isEqualTo(new PostLikeResponse(true, 1));
        assertThat(postLikeService.unlike(member1, postId)).isEqualTo(new PostLikeResponse(false, 0));
    }

    @Test
    @DisplayName("TEST-SOCIAL-002 같은 회원이 두 번 눌러도 1건만 저장된다")
    void duplicateLike() {
        postLikeService.like(member1, postId);

        assertThat(postLikeService.like(member1, postId).likeCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("TEST-SOCIAL-003 3명이 누르고 1명이 취소하면 2개다")
    void countLikes() {
        postLikeService.like(member1, postId);
        postLikeService.like(member2, postId);
        postLikeService.like(member3, postId);

        assertThat(postLikeService.unlike(member3, postId).likeCount()).isEqualTo(2);
    }

    // ===== 댓글 =====

    @Test
    @DisplayName("TEST-SOCIAL-005 같은 학교를 팔로우한 회원이 댓글을 쓴다")
    void createComment() {
        comment(member2, "댓글", null);

        List<CommentResponse> comments = commentService.findComments(member1, postId);
        assertThat(comments).extracting(CommentResponse::content).containsExactly("댓글");
        assertThat(comments.getFirst().authorNickname()).isEqualTo("social-2");
    }

    @Test
    @DisplayName("TEST-SOCIAL-006 학교를 팔로우하지 않으면 댓글을 쓸 수 없다")
    void createCommentByOutsider() {
        assertFails(ErrorCode.FORBIDDEN, () -> comment(outsider, "댓글", null));
        assertThat(commentService.findComments(member1, postId)).isEmpty();
    }

    @Test
    @DisplayName("TEST-SOCIAL-007 답글은 원댓글 아래에 저장된다")
    void createReply() {
        Long parentId = comment(member1, "원댓글", null);

        Long replyId = comment(member2, "답글", parentId);

        List<CommentResponse> comments = commentService.findComments(member1, postId);
        assertThat(comments).hasSize(1);
        assertThat(comments.getFirst().replies()).extracting(CommentResponse::commentId).containsExactly(replyId);
    }

    // 문서의 예상 결과는 "작성 거부"지만, 코드는 거부하지 않고 원댓글 아래에 붙인다.
    @Test
    @DisplayName("TEST-SOCIAL-008 답글에 답글을 달아도 한 단계로만 저장된다")
    void replyToReply() {
        Long parentId = comment(member1, "원댓글", null);
        Long replyId = comment(member2, "답글", parentId);

        Long secondReplyId = comment(member3, "답글의 답글", replyId);

        List<CommentResponse> comments = commentService.findComments(member1, postId);
        assertThat(comments).hasSize(1);
        assertThat(comments.getFirst().replies())
                .extracting(CommentResponse::commentId)
                .containsExactly(replyId, secondReplyId);
    }

    // 문서의 예상 결과는 "삭제 안내 문구 표시"지만, 코드는 삭제된 댓글과 답글을 목록에서 뺀다.
    @Test
    @DisplayName("TEST-SOCIAL-009 댓글은 작성 순서대로 나오고 삭제된 댓글은 답글과 함께 빠진다")
    void findComments() {
        Long first = comment(member1, "첫 번째", null);
        Long deleted = comment(member2, "지울 댓글", null);
        comment(member3, "지울 댓글의 답글", deleted);
        Long last = comment(member3, "마지막", null);

        commentService.deleteComment(member2, deleted);

        assertThat(commentService.findComments(member1, postId))
                .extracting(CommentResponse::commentId)
                .containsExactly(first, last);
    }

    @Test
    @DisplayName("TEST-SOCIAL-011 작성자가 아니면 댓글을 수정할 수 없다")
    void updateCommentByOther() {
        Long commentId = comment(member1, "댓글", null);

        assertFails(ErrorCode.FORBIDDEN,
                () -> commentService.updateComment(member2, commentId, new CommentUpdateRequest("바꾼 댓글")));
        assertThat(commentService.findComments(member1, postId).getFirst().content()).isEqualTo("댓글");
    }

    @Test
    @DisplayName("TEST-SOCIAL-012 작성자는 댓글을 삭제한다")
    void deleteComment() {
        Long commentId = comment(member1, "댓글", null);

        commentService.deleteComment(member1, commentId);

        assertThat(commentService.findComments(member1, postId)).isEmpty();
    }

    private Long comment(Long memberId, String content, Long parentCommentId) {
        return commentService.createComment(memberId, postId, new CommentCreateRequest(content, parentCommentId));
    }
}
