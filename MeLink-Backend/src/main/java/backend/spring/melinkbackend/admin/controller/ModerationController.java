package backend.spring.melinkbackend.admin.controller;

import backend.spring.melinkbackend.admin.dto.ModerationDto.*;
import backend.spring.melinkbackend.admin.service.ModerationService;
import backend.spring.melinkbackend.common.response.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class ModerationController {
    private final ModerationService service;

    @GetMapping("/review")
    public ApiResponse<Page<Review>> reviews(@RequestParam String type, @RequestParam(required = false) Long id,
                                             @RequestParam(defaultValue = "") String status,
                                             @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success("AI 결과 목록", service.reviews(type, id, status, page));
    }

    @PatchMapping("/review/{id}")
    public ApiResponse<Void> review(@AuthenticationPrincipal(expression = "memberId") Long adminId,
                                    @PathVariable long id, @RequestParam String type) {
        service.review(adminId, type, id);
        return ApiResponse.success("검수 완료", null);
    }

    @PatchMapping("/review/{id}/content")
    public ApiResponse<Void> editReview(@AuthenticationPrincipal(expression = "memberId") Long adminId,
                                        @PathVariable long id, @RequestParam String type,
                                        @Valid @RequestBody ReviewEdit edit) {
        service.editReview(adminId, type, id, edit);
        return ApiResponse.success("수정 완료", null);
    }

    @GetMapping("/posts/schools")
    public ApiResponse<List<School>> schools() {
        return ApiResponse.success("학교 목록", service.schools());
    }

    @GetMapping("/posts")
    public ApiResponse<Page<Content>> search(@RequestParam(defaultValue = "POST") String type,
                                              @RequestParam(defaultValue = "") String keyword,
                                              @RequestParam(required = false) Long schoolId,
                                              @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success("게시글·댓글 목록", service.search(type, keyword, schoolId, page));
    }

    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> remove(@AuthenticationPrincipal(expression = "memberId") Long adminId,
                                     @PathVariable long id, @RequestParam String type) {
        service.remove(adminId, type, id);
        return ApiResponse.success("숨김 처리 완료", null);
    }

    @GetMapping("/reports")
    public ApiResponse<Page<Report>> reports(@RequestParam(defaultValue = "") String type,
                                            @RequestParam(defaultValue = "") String status,
                                            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success("신고 목록", service.reports(type, status, page));
    }

    @GetMapping("/reports/{id}")
    public ApiResponse<Detail> detail(@PathVariable long id) {
        return ApiResponse.success("신고 상세", service.detail(id));
    }

    @PatchMapping("/reports/{id}")
    public ApiResponse<Void> resolve(@AuthenticationPrincipal(expression = "memberId") Long adminId,
                                      @PathVariable long id, @Valid @RequestBody Decision decision) {
        service.resolve(adminId, id, decision.hide());
        return ApiResponse.success("신고 처리 완료", null);
    }
}
