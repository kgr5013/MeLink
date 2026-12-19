package backend.spring.melinkbackend.school.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.school.dto.SchoolFollowRequest;
import backend.spring.melinkbackend.school.dto.SchoolFollowResponse;
import backend.spring.melinkbackend.school.dto.SchoolFollowerResponse;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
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

// 학교 팔로우·언팔로우·대표 학교 (회원 전용)
@RestController
@RequiredArgsConstructor
public class SchoolFollowController {

    private final SchoolFollowService schoolFollowService;

    // 공개 API (SecurityConfig permitAll 대상: GET /api/schools/**)
    @GetMapping("/api/schools/{schoolId}/followers")
    public ApiResponse<List<SchoolFollowerResponse>> findFollowers(
            @PathVariable Long schoolId,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success("팔로워 조회 성공", schoolFollowService.findFollowers(schoolId, page));
    }

    @GetMapping("/api/school-follows")
    public ApiResponse<List<SchoolFollowResponse>> findMyFollows(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("팔로우 학교 조회 성공", schoolFollowService.findAllFollows(memberId));
    }

    @PostMapping("/api/school-follows")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> follow(
            @Valid @RequestBody SchoolFollowRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        schoolFollowService.follow(memberId, request.schoolId());
        return ApiResponse.success("학교를 팔로우했습니다.", null);
    }

    @DeleteMapping("/api/school-follows/{schoolId}")
    public ApiResponse<Void> unfollow(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        schoolFollowService.unfollow(memberId, schoolId);
        return ApiResponse.success("팔로우를 해제했습니다.", null);
    }

    @PatchMapping("/api/school-follows/{schoolId}/representative")
    public ApiResponse<Void> changeRepresentative(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        schoolFollowService.changeRepresentative(memberId, schoolId);
        return ApiResponse.success("대표 학교를 변경했습니다.", null);
    }
}