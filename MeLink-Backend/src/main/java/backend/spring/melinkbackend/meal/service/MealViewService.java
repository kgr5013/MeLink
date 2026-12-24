package backend.spring.melinkbackend.meal.service;

import backend.spring.melinkbackend.meal.dto.MealDayResponse;
import backend.spring.melinkbackend.meal.dto.MealPageResponse;
import backend.spring.melinkbackend.meal.dto.MealSchoolOption;
import backend.spring.melinkbackend.meal.exception.MealPremiumRequiredException;
import backend.spring.melinkbackend.meal.mapper.MealQueryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MealViewService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final MealQueryMapper mealQueryMapper;
    private final MealQueryService mealQueryService;

    // 하루 급식 (date 없으면 오늘)
    @Transactional(readOnly = true)
    public MealPageResponse getDayMeals(Long memberId, Long schoolId, LocalDate date) {
        LocalDate day = (date != null) ? date : LocalDate.now(SEOUL);
        boolean premium = mealQueryMapper.existsActivePremium(memberId);
        return buildPage(memberId, schoolId, day, day, premium);
    }

    // 주간 급식 (유료 회원만, 월~금)
    @Transactional(readOnly = true)
    public MealPageResponse getWeekMeals(Long memberId, Long schoolId, LocalDate date) {
        boolean premium = mealQueryMapper.existsActivePremium(memberId);
        if (!premium) {
            throw new MealPremiumRequiredException();
        }
        LocalDate base = (date != null) ? date : LocalDate.now(SEOUL);
        LocalDate monday = base.with(DayOfWeek.MONDAY);
        LocalDate friday = monday.plusDays(4);
        return buildPage(memberId, schoolId, monday, friday, true);
    }

    private MealPageResponse buildPage(Long memberId, Long schoolId,
                                       LocalDate from, LocalDate to, boolean premium) {
        List<MealSchoolOption> schools = mealQueryMapper.findFollowedSchools(memberId);
        MealSchoolOption school = pickSchool(schools, schoolId);

        // TODO MEAL-006: 자녀 알레르기 번호 채우기
        List<Integer> childAllergyNumbers = new ArrayList<>();

        if (school == null) {
            return new MealPageResponse(null, null, schools, from, to, premium,
                    childAllergyNumbers, new ArrayList<>());
        }

        List<MealDayResponse> days = mealQueryService.getMeals(school.getSchoolId(), from, to, premium);
        return new MealPageResponse(school.getSchoolId(), school.getSchoolName(), schools,
                from, to, premium, childAllergyNumbers, days);
    }

    // 요청한 학교가 팔로우 목록에 있으면 그 학교, 없으면 첫 번째(대표) 학교
    private MealSchoolOption pickSchool(List<MealSchoolOption> schools, Long schoolId) {
        if (schools.isEmpty()) {
            return null;
        }
        if (schoolId != null) {
            for (int i = 0; i < schools.size(); i++) {
                if (schools.get(i).getSchoolId().equals(schoolId)) {
                    return schools.get(i);
                }
            }
        }
        return schools.get(0);
    }
}