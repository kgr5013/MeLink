package backend.spring.melinkbackend.todo.controller;

import backend.spring.melinkbackend.todo.service.CalendarConnectService;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

// 구글 계정 연결: 할 일 화면 → 구글 동의 화면 → callback → 할 일 화면
// 실패하면 /tasks?calendar=사유 로 돌아가고, 안내 문구는 todo-list.js가 보여 준다.
@Slf4j
@Controller
@RequiredArgsConstructor
public class CalendarConnectController {

    private static final String STATE = "google.calendar.state";
    private static final String TODO_PAGE = "redirect:/tasks";

    private final CalendarConnectService calendarConnectService;

    @GetMapping("/calendar/google/connect")
    public String connect(@AuthenticationPrincipal(expression = "memberId") Long memberId, HttpSession session) {
        if (memberId == null) {
            return "redirect:/login";
        }
        if (!calendarConnectService.isPremiumMember(memberId)) {
            return TODO_PAGE;
        }
        if (!calendarConnectService.isConfigured()) {
            return TODO_PAGE + "?calendar=preparing";
        }
        // 다른 사람이 만든 callback 주소로 연결되지 않게 확인용 값을 세션에 둔다.
        String state = UUID.randomUUID().toString();
        session.setAttribute(STATE, state);
        return "redirect:" + calendarConnectService.createAuthorizationUrl(state);
    }

    @GetMapping("/calendar/google/callback")
    public String callback(@AuthenticationPrincipal(expression = "memberId") Long memberId,
                           @RequestParam(required = false) String code,
                           @RequestParam(required = false) String state,
                           HttpSession session) {
        if (memberId == null) {
            return "redirect:/login";
        }
        Object savedState = session.getAttribute(STATE);
        session.removeAttribute(STATE);
        if (savedState == null || !savedState.equals(state)) {
            return TODO_PAGE + "?calendar=failed";
        }
        // 회원이 구글 화면에서 취소하면 code 없이 돌아온다.
        if (code == null) {
            return TODO_PAGE + "?calendar=denied";
        }
        if (!calendarConnectService.isPremiumMember(memberId)) {
            return TODO_PAGE;
        }
        try {
            boolean connected = calendarConnectService.connect(memberId, code);
            return connected ? TODO_PAGE : TODO_PAGE + "?calendar=denied";
        } catch (RestClientException e) {
            log.warn("구글 계정 연결 실패. memberId={}, 사유={}", memberId,
                    e instanceof RestClientResponseException response
                            ? response.getResponseBodyAsString() : e.getMessage());
            return TODO_PAGE + "?calendar=failed";
        }
    }
}
