package backend.spring.melinkbackend.ai.scheduler;

import backend.spring.melinkbackend.ai.service.AiMealService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MealAiScheduler {

    private final AiMealService aiMealService;

    @Scheduled(fixedDelay = 600_000, initialDelay = 60_000)
    public void translateMenus() {
        try {
            aiMealService.translatePendingMenus();
        } catch (Exception e) {
            log.error("급식 메뉴 번역 실패. 다음 실행 때 다시 시도한다.", e);
        }
    }
}
