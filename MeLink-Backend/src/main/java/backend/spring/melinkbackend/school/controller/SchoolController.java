package backend.spring.melinkbackend.school.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.member.security.JwtFilter;
import backend.spring.melinkbackend.school.dto.SchoolResponse;
import backend.spring.melinkbackend.school.service.SchoolService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 학교 검색·상세 (공개) + 관리자 학교 동기화
// 공개 검색에서는 익명 사용자의 principal을 null로 받는다.
@RestController
@RequiredArgsConstructor
public class SchoolController {

    private final SchoolService schoolService;

    @GetMapping("/api/schools")
    public ApiResponse<List<SchoolResponse>> searchSchools(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size,
            @AuthenticationPrincipal JwtFilter.Principal principal) {
        Long memberId = principal == null ? null : principal.memberId();
        return ApiResponse.success("학교 검색 성공", schoolService.searchSchools(keyword, memberId, page, size));
    }

    @GetMapping("/api/schools/{schoolId}")
    public ApiResponse<SchoolResponse> findSchool(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("학교 조회 성공", schoolService.findSchool(schoolId, memberId));
    }

    @PostMapping("/api/admin/schools/sync")
    public ApiResponse<Integer> syncSchools() {
        return ApiResponse.success("학교 정보 동기화 완료", schoolService.syncSchools());
    }
}
