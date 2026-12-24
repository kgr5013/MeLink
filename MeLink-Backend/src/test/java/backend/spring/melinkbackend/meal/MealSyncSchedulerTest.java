package backend.spring.melinkbackend.meal;

import backend.spring.melinkbackend.meal.service.MealSyncScheduler;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// 수동 실행용: 확인할 때만 아래 @Disabled 줄을 주석 처리하고 실행
@Disabled("수동 실행용: 스케줄러 흐름 확인")
@SpringBootTest
class MealSyncSchedulerTest {

    @Autowired
    MealSyncScheduler mealSyncScheduler;

    @Test
    void syncMealsForFollowedSchools() {
        // 새벽 5시에 자동으로 도는 메서드를 지금 직접 호출
        mealSyncScheduler.syncFollowedSchools();
        System.out.println("스케줄러 실행 끝");
    }
}