package backend.spring.melinkbackend.ai.controller;

import backend.spring.melinkbackend.ai.dto.LetterCategory;
import backend.spring.melinkbackend.ai.dto.LetterCompareResponse;
import backend.spring.melinkbackend.ai.dto.LetterDetailResponse;
import backend.spring.melinkbackend.ai.dto.LetterListResponse;
import backend.spring.melinkbackend.ai.dto.LetterSort;
import backend.spring.melinkbackend.ai.service.LetterService;
import backend.spring.melinkbackend.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class LetterController {
    private final LetterService letterService;

    @GetMapping("/api/letters")
    public ApiResponse<List<LetterListResponse>> findLetters(
            @RequestParam(required = false) LetterCategory category,
            @RequestParam(defaultValue = "LATEST") LetterSort sort,
            @RequestParam(defaultValue = "0") int page,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("가정통신문 목록 조회 성공",
                letterService.findLetters(memberId, category, sort, page));
    }

    @GetMapping("/api/letters/{noticeId}")
    public ApiResponse<LetterDetailResponse> findLetter(
            @PathVariable Long noticeId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("가정통신문 조회 성공", letterService.findLetter(memberId, noticeId));
    }

    @GetMapping("/api/letters/{noticeId}/compare")
    public ApiResponse<LetterCompareResponse> compareLetter(
            @PathVariable Long noticeId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("원문·정리문 조회 성공", letterService.compareLetter(memberId, noticeId));
    }

    @PostMapping("/api/letters/{noticeId}/retry")
    public ApiResponse<Void> retryLetter(
            @PathVariable Long noticeId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        letterService.retryLetter(memberId, noticeId);
        return ApiResponse.success("다시 정리를 요청했습니다.", null);
    }
}
