package backend.spring.melinkbackend.meal;

import backend.spring.melinkbackend.meal.service.MealSyncService;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

@Disabled("수동 실행용: 실제 NEIS와 DB를 사용")
@SpringBootTest
class MealSyncServiceTest {

    @Autowired
    MealSyncService mealSyncService;

    @Test
    void syncSchoolMealsFromNeis() {
        Long schoolId = 9003L;   // schools 테이블의 school_id

        int count = mealSyncService.syncSchoolMeals(
                schoolId, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 19));

        System.out.println("저장한 급식 수: " + count);
    }
}