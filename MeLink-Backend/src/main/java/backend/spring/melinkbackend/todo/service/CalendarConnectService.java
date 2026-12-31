package backend.spring.melinkbackend.todo.service;

import backend.spring.melinkbackend.todo.client.GoogleCalendarClient;
import backend.spring.melinkbackend.todo.client.GoogleTokens;
import backend.spring.melinkbackend.todo.domain.CalendarIntegration;
import backend.spring.melinkbackend.todo.mapper.CalendarMapper;
import backend.spring.melinkbackend.todo.mapper.TodoMapper;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 구글 계정 연결 (FUNC-TODO-009, REQ-TOD-004). 유료 회원 전용.
@Slf4j
@Service
@RequiredArgsConstructor
public class CalendarConnectService {

    private final CalendarMapper calendarMapper;
    private final TodoMapper todoMapper;
    private final GoogleCalendarClient googleCalendarClient;
    private final CalendarTokenCipher tokenCipher;

    public boolean isConfigured() {
        return googleCalendarClient.isConfigured() && tokenCipher.isConfigured();
    }

    public boolean isPremiumMember(Long memberId) {
        return todoMapper.isPremiumMember(memberId);
    }

    public String createAuthorizationUrl(String state) {
        return googleCalendarClient.createAuthorizationUrl(state);
    }

    // 회원이 구글 화면에서 캘린더 권한을 체크하지 않았으면 false
    @Transactional
    public boolean connect(Long memberId, String code) {
        GoogleTokens tokens = googleCalendarClient.requestTokens(code);
        if (tokens.refreshToken() == null || tokens.scope() == null
                || !tokens.scope().contains(GoogleCalendarClient.CALENDAR_SCOPE)) {
            log.warn("구글 캘린더 권한이 없어 연결하지 않음. memberId={}", memberId);
            return false;
        }
        String email = googleCalendarClient.fetchEmail(tokens.accessToken());
        String accessToken = tokenCipher.encrypt(tokens.accessToken());
        String refreshToken = tokenCipher.encrypt(tokens.refreshToken());

        CalendarIntegration integration = calendarMapper.findIntegration(memberId);
        if (integration == null) {
            calendarMapper.insertIntegration(memberId, email, accessToken, refreshToken, tokens.expiresAt());
            log.info("구글 캘린더 연결 완료. memberId={}", memberId);
            return true;
        }
        // 다른 구글 계정으로 바꾸면 새 계정에 일정을 처음부터 다시 만든다.
        if (!Objects.equals(integration.googleAccountEmail(), email)) {
            calendarMapper.deleteAllEvents(memberId);
        }
        calendarMapper.updateIntegration(memberId, email, accessToken, refreshToken, tokens.expiresAt());
        log.info("구글 캘린더 다시 연결 완료. memberId={}", memberId);
        return true;
    }
}
