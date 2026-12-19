package backend.spring.melinkbackend.social.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.social.dto.CommentCreateRequest;
import backend.spring.melinkbackend.social.dto.CommentResponse;
import backend.spring.melinkbackend.social.dto.CommentUpdateRequest;
import backend.spring.melinkbackend.social.dto.PostLikeResponse;
import backend.spring.melinkbackend.social.service.CommentService;
import backend.spring.melinkbackend.social.service.PostLikeService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// 좋아요·댓글 API (회원 전용)
@RestController
@RequiredArgsConstructor
public class SocialController {

    private final PostLikeService postLikeService;
    private final CommentService commentService;

    @PostMapping("/api/posts/{postId}/likes")
    public ApiResponse<PostLikeResponse> like(
            @PathVariable Long postId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("좋아요를 눌렀습니다.", postLikeService.like(memberId, postId));
    }

    @DeleteMapping("/api/posts/{postId}/likes")
    public ApiResponse<PostLikeResponse> unlike(
            @PathVariable Long postId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("좋아요를 취소했습니다.", postLikeService.unlike(memberId, postId));
    }

    @GetMapping("/api/posts/{postId}/comments")
    public ApiResponse<List<CommentResponse>> findComments(
            @PathVariable Long postId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("댓글 조회 성공", commentService.findComments(memberId, postId));
    }

    @PostMapping("/api/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> createComment(
            @PathVariable Long postId,
            @Valid @RequestBody CommentCreateRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("댓글을 등록했습니다.", commentService.createComment(memberId, postId, request));
    }

    @PatchMapping("/api/comments/{commentId}")
    public ApiResponse<Void> updateComment(
            @PathVariable Long commentId,
            @Valid @RequestBody CommentUpdateRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        commentService.updateComment(memberId, commentId, request);
        return ApiResponse.success("댓글을 수정했습니다.", null);
    }

    @DeleteMapping("/api/comments/{commentId}")
    public ApiResponse<Void> deleteComment(
            @PathVariable Long commentId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        commentService.deleteComment(memberId, commentId);
        return ApiResponse.success("댓글을 삭제했습니다.", null);
    }
}