package backend.spring.melinkbackend.todo.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.todo.client.GoogleCalendarClient;
import backend.spring.melinkbackend.todo.client.GoogleDisconnectedException;
import backend.spring.melinkbackend.todo.client.GoogleTokens;
import backend.spring.melinkbackend.todo.domain.CalendarIntegration;
import backend.spring.melinkbackend.todo.dto.CalendarDeletedRow;
import backend.spring.melinkbackend.todo.dto.CalendarStatusResponse;
import backend.spring.melinkbackend.todo.dto.CalendarTodoRow;
import backend.spring.melinkbackend.todo.mapper.CalendarMapper;
import backend.spring.melinkbackend.todo.mapper.TodoMapper;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

// 할 일 → 구글 캘린더 동기화 (FUNC-TODO-010, REQ-TOD-004)
// tasks와 calendar_events를 비교해서 다른 것만 구글에 보낸다. 그래서 할 일을 다른 기능이 만들어도 반영된다.
@Slf4j
@Service
@RequiredArgsConstructor
public class CalendarSyncService {

    private static final String SYNCED = "SYNCED";
    private static final String FAILED = "FAILED";
    private static final int EVENT_TITLE_MAX_LENGTH = 255;

    private final CalendarMapper calendarMapper;
    private final TodoMapper todoMapper;
    private final GoogleCalendarClient googleCalendarClient;
    private final CalendarTokenCipher tokenCipher;

    // 같은 회원의 동기화가 동시에 돌면 일정이 두 번 만들어지므로 회원별로 한 번씩만 돌린다.
    private final Map<Long, Object> locks = new ConcurrentHashMap<>();

    // 가정통신문에서 새로 생긴 할 일은 화면을 열지 않아도 여기서 등록된다.
    @Scheduled(fixedDelayString = "PT10M", initialDelayString = "PT1M")
    public void syncAllMembers() {
        for (Long memberId : calendarMapper.findSyncMemberIds()) {
            try {
                syncIfConnected(memberId);
            } catch (RuntimeException e) {
                log.error("캘린더 동기화 실패. memberId={}", memberId, e);
            }
        }
    }

    // 할 일 화면에서 호출: 동기화하고 결과 상태를 돌려준다.
    public CalendarStatusResponse sync(Long memberId) {
        if (!todoMapper.isPremiumMember(memberId)) {
            throw new BusinessException(ErrorCode.PAID_ONLY, "구글 캘린더 연동은 유료 회원만 이용할 수 있습니다.");
        }
        syncIfConnected(memberId);

        CalendarIntegration integration = calendarMapper.findIntegration(memberId);
        if (integration == null) {
            return new CalendarStatusResponse("OFF", null, 0, 0);
        }
        return new CalendarStatusResponse(
                integration.syncEnabled() ? "CONNECTED" : "RECONNECT",
                integration.googleAccountEmail(),
                calendarMapper.countEvents(memberId, SYNCED),
                calendarMapper.countEvents(memberId, FAILED));
    }

    private void syncIfConnected(Long memberId) {
        synchronized (locks.computeIfAbsent(memberId, id -> new Object())) {
            CalendarIntegration integration = calendarMapper.findIntegration(memberId);
            if (integration == null || !integration.syncEnabled()) {
                return;
            }
            try {
                String accessToken = getAccessToken(integration);
                deleteRemovedEvents(memberId, accessToken);
                saveChangedEvents(integration, accessToken);
            } catch (GoogleDisconnectedException e) {
                log.warn("구글 캘린더 연결 끊김. memberId={}, 사유={}", memberId, e.getMessage());
                calendarMapper.disableSync(memberId);
            } catch (RestClientException e) {
                // 토큰 갱신이나 네트워크 오류. 바뀐 할 일은 다음 동기화 때 다시 보낸다.
                logGoogleError(memberId, e);
            }
        }
    }

    // 만료 1분 전부터는 새로 받는다.
    private String getAccessToken(CalendarIntegration integration) {
        String refreshToken;
        try {
            if (integration.tokenExpiresAt() != null
                    && integration.tokenExpiresAt().isAfter(LocalDateTime.now().plusMinutes(1))) {
                return tokenCipher.decrypt(integration.accessToken());
            }
            refreshToken = tokenCipher.decrypt(integration.refreshToken());
        } catch (RuntimeException e) {
            // 암호화 키가 바뀌면 저장한 토큰을 읽을 수 없다.
            throw new GoogleDisconnectedException("저장된 토큰을 읽을 수 없습니다.");
        }
        GoogleTokens tokens = googleCalendarClient.refreshTokens(refreshToken);
        calendarMapper.updateAccessToken(integration.memberId(),
                tokenCipher.encrypt(tokens.accessToken()), tokens.expiresAt());
        return tokens.accessToken();
    }

    private void deleteRemovedEvents(Long memberId, String accessToken) {
        for (CalendarDeletedRow row : calendarMapper.findDeletedRows(memberId)) {
            if (row.googleEventId() != null) {
                try {
                    googleCalendarClient.deleteEvent(accessToken, row.googleEventId());
                } catch (RestClientException e) {
                    handleEventError(memberId, e);
                    calendarMapper.updateSyncStatus(row.eventId(), FAILED);
                    continue;
                }
            }
            calendarMapper.deleteEvent(row.eventId());
        }
    }

    private void saveChangedEvents(CalendarIntegration integration, String accessToken) {
        for (CalendarTodoRow row : calendarMapper.findTodoRows(integration.memberId())) {
            String title = createEventTitle(row);
            if (isSame(row, title)) {
                continue;
            }
            try {
                saveEvent(integration, accessToken, row, title);
            } catch (RestClientException e) {
                markFailed(integration, row, title);
                handleEventError(integration.memberId(), e);
            }
        }
    }

    private void saveEvent(CalendarIntegration integration, String accessToken, CalendarTodoRow row, String title) {
        String googleEventId = row.googleEventId();
        // 구글에서 이미 없어진 일정이면 새로 만든다.
        if (googleEventId == null || !googleCalendarClient.updateEvent(
                accessToken, googleEventId, title, row.taskDescription(), row.dueDate())) {
            googleEventId = googleCalendarClient.createEvent(
                    accessToken, title, row.taskDescription(), row.dueDate());
        }
        if (row.eventId() == null) {
            calendarMapper.insertEvent(integration.memberId(), integration.integrationId(), row.taskId(),
                    title, row.taskDescription(), row.dueDate(), googleEventId, SYNCED);
        } else {
            calendarMapper.updateEvent(row.eventId(), title, row.taskDescription(), row.dueDate(),
                    googleEventId, SYNCED);
        }
    }

    private void markFailed(CalendarIntegration integration, CalendarTodoRow row, String title) {
        if (row.eventId() == null) {
            calendarMapper.insertEvent(integration.memberId(), integration.integrationId(), row.taskId(),
                    title, row.taskDescription(), row.dueDate(), null, FAILED);
        } else {
            calendarMapper.updateSyncStatus(row.eventId(), FAILED);
        }
    }

    // 끝낸 할 일은 제목 앞에 ✓를 붙인다.
    private String createEventTitle(CalendarTodoRow row) {
        String title = row.completed() ? "✓ " + row.taskTitle() : row.taskTitle();
        return title.length() > EVENT_TITLE_MAX_LENGTH ? title.substring(0, EVENT_TITLE_MAX_LENGTH) : title;
    }

    private boolean isSame(CalendarTodoRow row, String title) {
        return SYNCED.equals(row.syncStatus())
                && title.equals(row.eventTitle())
                && Objects.equals(row.taskDescription(), row.eventDescription())
                && row.dueDate().equals(row.eventDate());
    }

    // 구글에 연결 자체가 안 되면 나머지도 실패하므로 바로 멈춘다.
    private void handleEventError(Long memberId, RestClientException e) {
        if (e instanceof ResourceAccessException) {
            throw e;
        }
        logGoogleError(memberId, e);
    }

    private void logGoogleError(Long memberId, RestClientException e) {
        String reason = e instanceof RestClientResponseException response
                ? response.getStatusCode() + " " + response.getResponseBodyAsString()
                : e.getMessage();
        log.warn("구글 캘린더 요청 실패. memberId={}, 사유={}", memberId, reason);
    }
}
