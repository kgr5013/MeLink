package backend.spring.melinkbackend.post.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.post.dto.PostCreateRequest;
import backend.spring.melinkbackend.post.dto.PostDetailResponse;
import backend.spring.melinkbackend.post.dto.PostSummaryResponse;
import backend.spring.melinkbackend.post.dto.PostUpdateRequest;
import backend.spring.melinkbackend.post.service.PostService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// 학부모 게시판 API (회원 전용)
@RestController
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @GetMapping("/api/posts")
    public ApiResponse<List<PostSummaryResponse>> findPosts(
            @RequestParam(required = false) Long schoolId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("게시글 목록 조회 성공", postService.findPosts(memberId, schoolId, page, size));
    }

    @GetMapping("/api/posts/{postId}")
    public ApiResponse<PostDetailResponse> findPost(
            @PathVariable Long postId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("게시글 조회 성공", postService.findPost(memberId, postId));
    }

    @PostMapping("/api/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> createPost(
            @Valid @RequestBody PostCreateRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("게시글을 등록했습니다.", postService.createPost(memberId, request));
    }

    @PatchMapping("/api/posts/{postId}")
    public ApiResponse<Void> updatePost(
            @PathVariable Long postId,
            @Valid @RequestBody PostUpdateRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        postService.updatePost(memberId, postId, request);
        return ApiResponse.success("게시글을 수정했습니다.", null);
    }

    @DeleteMapping("/api/posts/{postId}")
    public ApiResponse<Void> deletePost(
            @PathVariable Long postId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        postService.deletePost(memberId, postId);
        return ApiResponse.success("게시글을 삭제했습니다.", null);
    }
}