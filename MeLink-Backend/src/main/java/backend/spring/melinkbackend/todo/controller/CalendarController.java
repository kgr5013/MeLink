package backend.spring.melinkbackend.todo.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.todo.dto.CalendarStatusResponse;
import backend.spring.melinkbackend.todo.service.CalendarSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// 구글 캘린더 동기화 API (유료 회원 전용)
@RestController
@RequiredArgsConstructor
public class CalendarController {

    private final CalendarSyncService calendarSyncService;

    @PostMapping("/api/calendar/sync")
    public ApiResponse<CalendarStatusResponse> sync(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("캘린더 동기화 완료", calendarSyncService.sync(memberId));
    }
}
