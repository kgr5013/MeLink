package backend.spring.melinkbackend.social.service;

import backend.spring.melinkbackend.post.service.PostService;
import backend.spring.melinkbackend.social.dto.PostLikeResponse;
import backend.spring.melinkbackend.social.mapper.SocialMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 학부모 게시글 좋아요 (FUNC-SOCIAL-001 ~ 004, REQ-SNS-001). 가정통신문은 대상이 아니다.
@Service
@RequiredArgsConstructor
public class PostLikeService {

    private final SocialMapper socialMapper;
    private final PostService postService;

    // 이미 눌렀으면 그대로 두고 현재 상태를 돌려준다.
    @Transactional
    public PostLikeResponse like(Long memberId, Long postId) {
        postService.findAccessiblePost(memberId, postId);
        socialMapper.savePostLike(postId, memberId);
        return new PostLikeResponse(true, socialMapper.countPostLikes(postId));
    }

    @Transactional
    public PostLikeResponse unlike(Long memberId, Long postId) {
        postService.findAccessiblePost(memberId, postId);
        socialMapper.deletePostLike(postId, memberId);
        return new PostLikeResponse(false, socialMapper.countPostLikes(postId));
    }
}