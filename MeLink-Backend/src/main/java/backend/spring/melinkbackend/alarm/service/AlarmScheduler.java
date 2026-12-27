package backend.spring.melinkbackend.alarm.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

// 알림 스케줄러 (@EnableScheduling은 급식 설정에서 이미 켜져 있음)
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmScheduler {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final AlarmScheduleService alarmScheduleService;

    // 매일 오전 8시: 마감 D-1·D-3 할 일 알림 (ALARM-009)
    @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Seoul")
    public void sendDeadlineAlarms() {
        int count = alarmScheduleService.sendDeadlineAlarms(LocalDate.now(SEOUL));
        log.info("[alarm] 마감 알림 {}건 생성", count);
    }

    // 매일 오후 6시: 내일 급식에 자녀 알레르기 메뉴가 있으면 알림 (ALARM-010)
    @Scheduled(cron = "0 0 18 * * *", zone = "Asia/Seoul")
    public void sendAllergyMealAlarms() {
        int count = alarmScheduleService.sendAllergyMealAlarms(LocalDate.now(SEOUL));
        log.info("[alarm] 알레르기 급식 알림 {}건 생성", count);
    }
}