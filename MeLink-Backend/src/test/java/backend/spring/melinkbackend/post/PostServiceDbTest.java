package backend.spring.melinkbackend.post;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.post.dto.PostCreateRequest;
import backend.spring.melinkbackend.post.dto.PostDetailResponse;
import backend.spring.melinkbackend.post.dto.PostSummaryResponse;
import backend.spring.melinkbackend.post.dto.PostUpdateRequest;
import backend.spring.melinkbackend.post.service.PostService;
import backend.spring.melinkbackend.support.DbTestSupport;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PostServiceDbTest extends DbTestSupport {

    @Autowired
    private PostService postService;

    private Long writerId;
    private Long otherId;
    private Long schoolId;
    private Long otherSchoolId;

    // 작성자와 다른 회원이 같은 학교를 팔로우한 상황
    @BeforeEach
    void setUp() {
        writerId = insertMember("post-writer");
        otherId = insertMember("post-other");
        schoolId = insertSchool("TEST-A", "테스트가람초등학교");
        otherSchoolId = insertSchool("TEST-B", "테스트나래초등학교");
        insertFollow(writerId, schoolId, true);
        insertFollow(otherId, schoolId, true);
    }

    @Test
    @DisplayName("TEST-POST-001 팔로우한 학교에 글을 쓴다")
    void createPost() {
        Long postId = createSamplePost();

        PostDetailResponse post = postService.findPost(writerId, postId);
        assertThat(post.title()).isEqualTo("제목");
        assertThat(post.content()).isEqualTo("본문");
        assertThat(post.mine()).isTrue();
    }

    @Test
    @DisplayName("TEST-POST-002 팔로우하지 않은 학교에는 글을 쓸 수 없다")
    void createPostInNotFollowedSchool() {
        assertFails(ErrorCode.FORBIDDEN,
                () -> postService.createPost(writerId, new PostCreateRequest(otherSchoolId, "제목", "본문")));
        assertThat(count("SELECT COUNT(*) FROM posts WHERE school_id = ?", otherSchoolId)).isZero();
    }

    @Test
    @DisplayName("TEST-POST-004 작성자는 글을 수정한다")
    void updatePost() {
        Long postId = createSamplePost();

        postService.updatePost(writerId, postId, new PostUpdateRequest("새 제목", "새 본문"));

        PostDetailResponse post = postService.findPost(writerId, postId);
        assertThat(post.title()).isEqualTo("새 제목");
        assertThat(post.content()).isEqualTo("새 본문");
    }

    @Test
    @DisplayName("TEST-POST-005 작성자가 아니면 수정할 수 없다")
    void updatePostByOther() {
        Long postId = createSamplePost();

        assertFails(ErrorCode.FORBIDDEN,
                () -> postService.updatePost(otherId, postId, new PostUpdateRequest("새 제목", "새 본문")));
        assertThat(postService.findPost(writerId, postId).title()).isEqualTo("제목");
    }

    @Test
    @DisplayName("TEST-POST-006 댓글과 좋아요가 있는 글을 지우면 더 이상 보이지 않는다")
    void deletePost() {
        Long postId = createSamplePost();
        insertComment(postId);
        insertLike(postId);

        postService.deletePost(writerId, postId);

        assertFails(ErrorCode.NOT_FOUND, () -> postService.findPost(writerId, postId));
        assertThat(postService.findPosts(writerId, schoolId, 0, null)).isEmpty();
    }

    @Test
    @DisplayName("TEST-POST-007 목록에 작성자, 작성 시간, 좋아요 수, 댓글 수가 나온다")
    void findPosts() {
        Long postId = createSamplePost();
        insertComment(postId);
        insertComment(postId);
        insertLike(postId);

        List<PostSummaryResponse> posts = postService.findPosts(writerId, schoolId, 0, null);

        assertThat(posts).hasSize(1);
        PostSummaryResponse post = posts.getFirst();
        assertThat(post.authorNickname()).isEqualTo("post-writer");
        assertThat(post.createdAt()).isNotNull();
        assertThat(post.likeCount()).isEqualTo(1);
        assertThat(post.commentCount()).isEqualTo(2);
    }

    private Long createSamplePost() {
        return postService.createPost(writerId, new PostCreateRequest(schoolId, "제목", "본문"));
    }

    private void insertComment(Long postId) {
        insert("INSERT INTO comments (post_id, member_id, content) VALUES (?, ?, '댓글')", postId, otherId);
    }

    private void insertLike(Long postId) {
        insert("INSERT INTO post_likes (post_id, member_id) VALUES (?, ?)", postId, otherId);
    }
}
