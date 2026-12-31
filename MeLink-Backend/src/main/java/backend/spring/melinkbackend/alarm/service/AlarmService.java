package backend.spring.melinkbackend.alarm.service;

import backend.spring.melinkbackend.alarm.domain.Alarm;
import backend.spring.melinkbackend.alarm.domain.AlarmType;
import backend.spring.melinkbackend.alarm.dto.AlarmPageResponse;
import backend.spring.melinkbackend.alarm.dto.AlarmResponse;
import backend.spring.melinkbackend.alarm.dto.AlarmSettingResponse;
import backend.spring.melinkbackend.alarm.mapper.AlarmMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmService {

    private static final int PAGE_SIZE = 20;
    private static final int PINNED_SIZE = 3;
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final AlarmMapper alarmMapper;
    private final AlarmSseService alarmSseService;
    private final AlarmEmailService alarmEmailService;

    // 알림 저장 + 실시간 전송 + 이메일 (다른 기능에서 이 메서드를 호출해 알림을 만듦)
    @Transactional
    public Long createAlarm(Long memberId, String notificationType, String title, String content,
                            String relatedType, Long relatedId) {
        Alarm alarm = new Alarm();
        alarm.setMemberId(memberId);
        alarm.setNotificationType(notificationType);
        alarm.setTitle(title);
        alarm.setContent(content);
        alarm.setRelatedType(relatedType);
        alarm.setRelatedId(relatedId);
        alarmMapper.insertAlarm(alarm);
        log.info("[alarm] 알림 생성. notificationId={}, memberId={}, type={}", alarm.getNotificationId(), memberId, notificationType);

        // 화면에 보낼 값 (DB 기본값과 같게 채움)
        alarm.setIsRead(false);
        alarm.setCreatedAt(LocalDateTime.now(SEOUL));

        deliverAfterCommit(memberId, AlarmResponse.from(alarm));
        return alarm.getNotificationId();
    }

    // DB 저장이 확정된 다음에 보냄 (중간에 실패해서 롤백되면 안 보냄)
    private void deliverAfterCommit(Long memberId, AlarmResponse response) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deliver(memberId, response);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deliver(memberId, response);
            }
        });
    }

    private void deliver(Long memberId, AlarmResponse response) {
        alarmSseService.send(memberId, response);
        if (alarmEmailService.isEmailType(response.notificationType())) {
            alarmEmailService.sendAlarmEmail(memberId, response);   // 비동기
        }
    }

    // 알림함 목록 (type이 없거나 잘못되면 전체)
    @Transactional(readOnly = true)
    public AlarmPageResponse findAlarms(Long memberId, String type, int page) {
        String filter = AlarmType.isValid(type) ? type : null;
        int safePage = Math.max(page, 0);

        // 한 개 더 가져와서 다음 페이지가 있는지 확인
        List<Alarm> rows = alarmMapper.findAlarms(memberId, filter, PAGE_SIZE + 1, safePage * PAGE_SIZE);
        boolean hasNext = rows.size() > PAGE_SIZE;
        int end = hasNext ? PAGE_SIZE : rows.size();

        List<AlarmResponse> items = new ArrayList<>();
        for (int i = 0; i < end; i++) {
            items.add(AlarmResponse.from(rows.get(i)));
        }

        List<Alarm> pinnedRows = alarmMapper.findUnreadAlarmsByType(memberId, AlarmType.DEADLINE, PINNED_SIZE);
        List<AlarmResponse> pinned = new ArrayList<>();
        for (int i = 0; i < pinnedRows.size(); i++) {
            pinned.add(AlarmResponse.from(pinnedRows.get(i)));
        }

        int unreadCount = alarmMapper.countUnread(memberId);
        return new AlarmPageResponse(items, pinned, hasNext, unreadCount);
    }

    // GNB 알림 배지용
    @Transactional(readOnly = true)
    public int findUnreadCount(Long memberId) {
        return alarmMapper.countUnread(memberId);
    }

    // 알림 1개 읽음 (내 알림이 아니면 없는 알림으로 처리)
    @Transactional
    public void updateRead(Long memberId, Long notificationId) {
        int updated = alarmMapper.updateRead(memberId, notificationId);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "알림을 찾을 수 없어요.");
        }
    }

    // 모두 읽음
    @Transactional
    public int updateAllRead(Long memberId) {
        return alarmMapper.updateAllRead(memberId);
    }

    // 모두 삭제 (유형과 관계없이 내 알림 전부)
    @Transactional
    public int deleteAllAlarms(Long memberId) {
        int deleted = alarmMapper.deleteAllAlarms(memberId);
        log.info("[alarm] 알림 모두 삭제. memberId={}, {}건", memberId, deleted);
        return deleted;
    }

    // 알림 1개 삭제 후 남은 미읽음 개수를 돌려줌 (내 알림이 아니면 없는 알림으로 처리)
    @Transactional
    public int deleteAlarm(Long memberId, Long notificationId) {
        int deleted = alarmMapper.deleteAlarm(memberId, notificationId);
        if (deleted == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "알림을 찾을 수 없어요.");
        }
        return alarmMapper.countUnread(memberId);
    }

    // 알림 수신 설정 조회
    @Transactional(readOnly = true)
    public AlarmSettingResponse findSetting(Long memberId) {
        Boolean enabled = alarmMapper.findEmailEnabled(memberId);
        if (enabled == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없어요.");
        }
        return new AlarmSettingResponse(enabled);
    }

    // 이메일 알림 켜기·끄기
    @Transactional
    public AlarmSettingResponse updateEmailEnabled(Long memberId, Boolean enabled) {
        if (enabled == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "emailEnabled 값이 필요해요.");
        }
        int updated = alarmMapper.updateEmailEnabled(memberId, enabled);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없어요.");
        }
        log.info("[alarm] 이메일 알림 설정 변경. memberId={}, enabled={}", memberId, enabled);
        return new AlarmSettingResponse(enabled);
    }
}