package backend.spring.melinkbackend.alarm.controller;

import backend.spring.melinkbackend.alarm.dto.AlarmPageResponse;
import backend.spring.melinkbackend.alarm.service.AlarmService;
import backend.spring.melinkbackend.member.security.JwtFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/alarms")
@RequiredArgsConstructor
public class AlarmApiController {

    private final AlarmService alarmService;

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

    @PatchMapping("/{notificationId}/read")
    public void updateRead(@AuthenticationPrincipal JwtFilter.Principal principal,
                           @PathVariable Long notificationId) {
        alarmService.updateRead(memberId(principal), notificationId);
    }

    @PatchMapping("/read-all")
    public int updateAllRead(@AuthenticationPrincipal JwtFilter.Principal principal) {
        return alarmService.updateAllRead(memberId(principal));
    }

    private Long memberId(JwtFilter.Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요해요.");
        }
        return principal.memberId();
    }
}