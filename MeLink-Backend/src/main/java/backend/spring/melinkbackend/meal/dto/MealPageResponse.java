package backend.spring.melinkbackend.meal.dto;

import java.time.LocalDate;
import java.util.List;

// 급식  화면에 내려주는 응답 (오늘·주간 공통)
public record MealPageResponse(Long schoolId, String schoolName,
                               LocalDate from, LocalDate to,
                               boolean premium, List<MealDayResponse> days) {
}
