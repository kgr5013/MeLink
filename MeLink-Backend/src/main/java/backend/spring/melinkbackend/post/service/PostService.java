package backend.spring.melinkbackend.post.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.post.domain.Post;
import backend.spring.melinkbackend.post.dto.PostCreateRequest;
import backend.spring.melinkbackend.post.dto.PostDetailResponse;
import backend.spring.melinkbackend.post.dto.PostSummaryResponse;
import backend.spring.melinkbackend.post.dto.PostUpdateRequest;
import backend.spring.melinkbackend.post.mapper.PostMapper;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 학부모 게시판 (FUNC-POST-001 ~ 010, REQ-POST-001 ~ 003)
// 같은 학교를 팔로우한 회원만 글을 쓰고 볼 수 있다.
@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;

    private final PostMapper postMapper;
    private final SchoolFollowService schoolFollowService;

    // schoolId가 없으면 팔로우한 모든 학교의 글을 보여준다.
    @Transactional(readOnly = true)
    public List<PostSummaryResponse> findPosts(Long memberId, Long schoolId, int page, Integer size) {
        List<Long> schoolIds;
        if (schoolId != null) {
            validateFollower(memberId, schoolId);
            schoolIds = List.of(schoolId);
        } else {
            schoolIds = schoolFollowService.findFollowSchoolIds(memberId);
            if (schoolIds.isEmpty()) {
                return List.of();
            }
        }
        int pageSize = (size == null || size <= 0) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        int offset = Math.max(page, 0) * pageSize;
        return postMapper.findAllPostsBySchoolIds(schoolIds, memberId, pageSize, offset);
    }

    @Transactional(readOnly = true)
    public PostDetailResponse findPost(Long memberId, Long postId) {
        Post post = findAccessiblePost(memberId, postId);
        return postMapper.findPostDetail(post.getPostId(), memberId);
    }

    @Transactional
    public Long createPost(Long memberId, PostCreateRequest request) {
        validateFollower(memberId, request.schoolId());
        Post post = new Post(memberId, request.schoolId(), request.title().trim(), request.content().trim());
        postMapper.savePost(post);
        log.info("게시글 등록. memberId={}, postId={}, schoolId={}", memberId, post.getPostId(), request.schoolId());
        return post.getPostId();
    }

    @Transactional
    public void updatePost(Long memberId, Long postId, PostUpdateRequest request) {
        Post post = findActivePost(postId);
        validateWriter(post, memberId);
        postMapper.updatePost(postId, request.title().trim(), request.content().trim());
        log.info("게시글 수정. memberId={}, postId={}", memberId, postId);
    }

    @Transactional
    public void deletePost(Long memberId, Long postId) {
        Post post = findActivePost(postId);
        validateWriter(post, memberId);
        postMapper.deletePost(postId);
        log.info("게시글 삭제. memberId={}, postId={}", memberId, postId);
    }

    // ===== 다른 패키지에서 쓰는 메서드 =====

    // social(좋아요·댓글)에서 사용: 삭제되지 않았고, 요청한 회원이 그 학교 팔로워인 글만 돌려준다.
    @Transactional(readOnly = true)
    public Post findAccessiblePost(Long memberId, Long postId) {
        Post post = findActivePost(postId);
        validateFollower(memberId, post.getSchoolId());
        return post;
    }

    // admin(게시글 관리·신고 처리)에서 사용: 작성자 확인 없이 숨김 처리
    @Transactional
    public void deletePostByAdmin(Long postId) {
        findActivePost(postId);
        postMapper.deletePost(postId);
    }

    private Post findActivePost(Long postId) {
        Post post = postMapper.findPostById(postId);
        if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "삭제되었거나 존재하지 않는 게시글입니다.");
        }
        return post;
    }

    private void validateFollower(Long memberId, Long schoolId) {
        if (!schoolFollowService.isFollowing(memberId, schoolId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "팔로우한 학교의 게시판만 이용할 수 있습니다.");
        }
    }

    private void validateWriter(Post post, Long memberId) {
        if (!post.isWrittenBy(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "본인이 작성한 게시글만 수정·삭제할 수 있습니다.");
        }
    }
}