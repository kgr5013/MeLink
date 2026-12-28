package backend.spring.melinkbackend.alarm.controller;

import backend.spring.melinkbackend.alarm.dto.AlarmPageResponse;
import backend.spring.melinkbackend.alarm.dto.AlarmSettingRequest;
import backend.spring.melinkbackend.alarm.dto.AlarmSettingResponse;
import backend.spring.melinkbackend.alarm.service.AlarmService;
import backend.spring.melinkbackend.alarm.service.AlarmSseService;
import backend.spring.melinkbackend.member.security.JwtFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/alarms")
@RequiredArgsConstructor
public class AlarmApiController {

    private final AlarmService alarmService;
    private final AlarmSseService alarmSseService;

    @GetMapping
    public AlarmPageResponse findAlarms(@AuthenticationPrincipal JwtFilter.Principal principal,
                                        @RequestParam(required = false) String type,
                                        @RequestParam(defaultValue = "0") int page) {
        return alarmService.findAlarms(memberId(principal), type, page);
    }

    @GetMapping("/unread-count")
    public int findUnreadCount(@AuthenticationPrincipal JwtFilter.Principal principal) {
        return alarmService.findUnreadCount(memberId(principal));
    }

    // 실시간 알림 연결 (SSE)
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal JwtFilter.Principal principal) {
        return alarmSseService.subscribe(memberId(principal));
    }

    @PatchMapping("/{notificationId}/read")
    public void updateRead(@AuthenticationPrincipal JwtFilter.Principal principal,
                           @PathVariable Long notificationId) {
        alarmService.updateRead(memberId(principal), notificationId);
    }

    @PatchMapping("/read-all")
    public int updateAllRead(@AuthenticationPrincipal JwtFilter.Principal principal) {
        return alarmService.updateAllRead(memberId(principal));
    }

    // 알림 모두 삭제
    @DeleteMapping
    public int deleteAllAlarms(@AuthenticationPrincipal JwtFilter.Principal principal) {
        return alarmService.deleteAllAlarms(memberId(principal));
    }

    // 알림 1개 삭제 (응답: 남은 미읽음 개수)
    @DeleteMapping("/{notificationId}")
    public int deleteAlarm(@AuthenticationPrincipal JwtFilter.Principal principal,
                           @PathVariable Long notificationId) {
        return alarmService.deleteAlarm(memberId(principal), notificationId);
    }

    // 알림 수신 설정
    @GetMapping("/settings")
    public AlarmSettingResponse findSetting(@AuthenticationPrincipal JwtFilter.Principal principal) {
        return alarmService.findSetting(memberId(principal));
    }

    @PatchMapping("/settings")
    public AlarmSettingResponse updateSetting(@AuthenticationPrincipal JwtFilter.Principal principal,
                                              @RequestBody AlarmSettingRequest request) {
        return alarmService.updateEmailEnabled(memberId(principal), request.emailEnabled());
    }

    private Long memberId(JwtFilter.Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요해요.");
        }
        return principal.memberId();
    }
}