package backend.spring.melinkbackend.social.service;

import backend.spring.melinkbackend.alarm.service.AlarmNotifyService;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.post.service.PostService;
import backend.spring.melinkbackend.social.domain.Comment;
import backend.spring.melinkbackend.social.dto.CommentCreateRequest;
import backend.spring.melinkbackend.social.dto.CommentResponse;
import backend.spring.melinkbackend.social.dto.CommentRow;
import backend.spring.melinkbackend.social.dto.CommentUpdateRequest;
import backend.spring.melinkbackend.social.mapper.SocialMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 학부모 게시글 댓글·대댓글 (FUNC-SOCIAL-005 ~ 011, REQ-SNS-002 ~ 003)
// 대댓글은 한 단계까지만: 대댓글에 답글을 달면 원댓글 아래로 붙인다.
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private final SocialMapper socialMapper;
    private final PostService postService;
    private final AlarmNotifyService alarmNotifyService;

    @Transactional(readOnly = true)
    public List<CommentResponse> findComments(Long memberId, Long postId) {
        postService.findAccessiblePost(memberId, postId);
        List<CommentRow> rows = socialMapper.findAllCommentsByPostId(postId);

        Map<Long, List<CommentResponse>> repliesByParentId = new LinkedHashMap<>();
        for (CommentRow row : rows) {
            if (row.parentCommentId() != null && !row.deleted()) {
                repliesByParentId.computeIfAbsent(row.parentCommentId(), key -> new ArrayList<>())
                        .add(toResponse(row, memberId, List.of()));
            }
        }

        List<CommentResponse> comments = new ArrayList<>();
        for (CommentRow row : rows) {
            if (row.parentCommentId() != null) {
                continue;
            }
            List<CommentResponse> replies = repliesByParentId.getOrDefault(row.commentId(), List.of());
            // 지운 댓글은 대댓글이 남아 있을 때만 "삭제된 댓글"로 보여준다.
            if (row.deleted() && replies.isEmpty()) {
                continue;
            }
            comments.add(toResponse(row, memberId, replies));
        }
        return comments;
    }

    @Transactional
    public Long createComment(Long memberId, Long postId, CommentCreateRequest request) {
        postService.findAccessiblePost(memberId, postId);
        Long parentCommentId = resolveParentCommentId(postId, request.parentCommentId());
        String content = request.content().trim();
        Comment comment = new Comment(postId, memberId, parentCommentId, content);
        socialMapper.saveComment(comment);
        log.info("댓글 등록. memberId={}, postId={}, commentId={}", memberId, postId, comment.getCommentId());
        // 원댓글 작성자·글쓴이에게 활동 알림 (본인 제외, FUNC-ALARM-018, 커밋 후 생성)
        alarmNotifyService.notifyComment(postId, comment.getCommentId(), parentCommentId, memberId, content);
        return comment.getCommentId();
    }

    @Transactional
    public void updateComment(Long memberId, Long commentId, CommentUpdateRequest request) {
        Comment comment = findActiveComment(commentId);
        validateWriter(comment, memberId);
        postService.findAccessiblePost(memberId, comment.getPostId());
        socialMapper.updateComment(commentId, request.content().trim());
        log.info("댓글 수정. memberId={}, commentId={}", memberId, commentId);
    }

    @Transactional
    public void deleteComment(Long memberId, Long commentId) {
        Comment comment = findActiveComment(commentId);
        validateWriter(comment, memberId);
        socialMapper.deleteComment(commentId);
        log.info("댓글 삭제. memberId={}, commentId={}", memberId, commentId);
    }

    // admin(게시글·댓글 관리, 신고 처리)에서 사용
    @Transactional
    public void deleteCommentByAdmin(Long commentId) {
        findActiveComment(commentId);
        socialMapper.deleteComment(commentId);
    }

    private Long resolveParentCommentId(Long postId, Long requestedParentId) {
        if (requestedParentId == null) {
            return null;
        }
        Comment parent = findActiveComment(requestedParentId);
        if (!parent.getPostId().equals(postId)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "같은 게시글의 댓글에만 답글을 달 수 있습니다.");
        }
        return parent.isReply() ? parent.getParentCommentId() : parent.getCommentId();
    }

    private Comment findActiveComment(Long commentId) {
        Comment comment = socialMapper.findCommentById(commentId);
        if (comment == null || Boolean.TRUE.equals(comment.getIsDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "삭제되었거나 존재하지 않는 댓글입니다.");
        }
        return comment;
    }

    private void validateWriter(Comment comment, Long memberId) {
        if (!comment.isWrittenBy(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "본인이 작성한 댓글만 수정·삭제할 수 있습니다.");
        }
    }

    private CommentResponse toResponse(CommentRow row, Long memberId, List<CommentResponse> replies) {
        return new CommentResponse(
                row.commentId(),
                row.authorId(),
                row.authorNickname(),
                row.deleted() ? null : row.content(),
                row.deleted(),
                row.authorId().equals(memberId),
                row.createdAt(),
                row.updatedAt(),
                replies);
    }
}