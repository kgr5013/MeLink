package backend.spring.melinkbackend.meal.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Slf4j
@Component
@RequiredArgsConstructor
public class MealSyncScheduler {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int DAYS_AHEAD = 13;

    private final MealSyncService mealSyncService;

    @Scheduled(cron = "0 0 5 * * *", zone = "Asia/Seoul")
    public void syncFollowedSchools() {
        LocalDate from = LocalDate.now(SEOUL);
        LocalDate to = from.plusDays(DAYS_AHEAD);

        for (Long schoolId : mealSyncService.findFollowedSchoolIds()) {
            try {
                mealSyncService.syncSchoolMeals(schoolId, from, to);
            } catch (Exception e) {
                // 한 학교가 실패해도 나머지 학교는 계속 진행
                log.warn("급식 가져오기 실패 schoolId={} : {}", schoolId, e.getMessage());
            }
        }
    }
}