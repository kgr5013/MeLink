package backend.spring.melinkbackend.meal.dto;

import java.time.LocalDate;
import java.util.List;

// 급식 화면 응답 (하루·주간 공통)
public record MealPageResponse(
        Long schoolId,
        String schoolName,
        List<MealSchoolOption> schools,
        LocalDate from,
        LocalDate to,
        boolean premium,
        List<Integer> childAllergyNumbers,
        boolean allergyRegistered,
        List<MealDayResponse> days
) {}