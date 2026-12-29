package backend.spring.melinkbackend.meal.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.meal.dto.MealDayResponse;
import backend.spring.melinkbackend.meal.dto.MealPageResponse;
import backend.spring.melinkbackend.meal.dto.MealSchoolOption;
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
    private final MealAllergyCodeParser mealAllergyCodeParser;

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
            throw new BusinessException(ErrorCode.PAID_ONLY, "주간 급식은 유료 회원만 볼 수 있어요.");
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

        if (school == null) {
            return new MealPageResponse(null, null, schools, from, to, premium,
                    new ArrayList<>(), false, new ArrayList<>());
        }

        List<Integer> childAllergyNumbers = findChildAllergyNumbers(memberId, school.getSchoolId());
        boolean allergyRegistered = !childAllergyNumbers.isEmpty();

        List<MealDayResponse> days = mealQueryService.getMeals(school.getSchoolId(), from, to, premium);
        return new MealPageResponse(school.getSchoolId(), school.getSchoolName(), schools,
                from, to, premium, childAllergyNumbers, allergyRegistered, days);
    }

    // 이 학교에 다니는 자녀들의 알레르기 번호 (중복 없이)
    private List<Integer> findChildAllergyNumbers(Long memberId, Long schoolId) {
        List<Integer> result = new ArrayList<>();
        List<String> codes = mealQueryMapper.findChildAllergyCodes(memberId, schoolId);

        for (int i = 0; i < codes.size(); i++) {
            List<Integer> numbers = mealAllergyCodeParser.parse(memberId, codes.get(i));
            for (int k = 0; k < numbers.size(); k++) {
                if (!result.contains(numbers.get(k))) {
                    result.add(numbers.get(k));
                }
            }
        }
        return result;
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