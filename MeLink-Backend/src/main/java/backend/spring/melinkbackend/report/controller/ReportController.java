package backend.spring.melinkbackend.report.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.report.dto.ReportCreateRequest;
import backend.spring.melinkbackend.report.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// 신고 API (회원 전용)
@RestController
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/api/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> createReport(
            @Valid @RequestBody ReportCreateRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("신고를 접수했습니다.", reportService.createReport(memberId, request));
    }
}