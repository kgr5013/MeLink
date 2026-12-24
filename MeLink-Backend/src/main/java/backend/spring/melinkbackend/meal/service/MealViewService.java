package backend.spring.melinkbackend.meal.service;

import backend.spring.melinkbackend.meal.dto.MealDayResponse;
import backend.spring.melinkbackend.meal.dto.MealPageResponse;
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

// 급식 화면용 서비스: 어느 학교를 보여줄지, 유료인지 판단하고 MealQueryService로 조회
@Service
@RequiredArgsConstructor
public class MealViewService {
    private static ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final MealQueryMapper mealQueryMapper;
    private final MealQueryService mealQueryService;

    // 오늘 급식: 무료·유료 모두
    @Transactional(readOnly = true)
    public MealPageResponse getTodayMeals(Long memberId){
        LocalDate today = LocalDate.now(SEOUL);
        return buildPage(memberId, today, today);
    }

    // 주간 급식: 유료만!! date가 속한 그 주의 월~금 (date가 없으면 이번주)
    @Transactional(readOnly = true)
    public MealPageResponse getWeekMeals(Long memberId, LocalDate date){
        if(!mealQueryMapper.existsActivePremium(memberId)){
            throw new MealPremiumRequiredException();
        }
        LocalDate base = (date != null) ? date : LocalDate.now(SEOUL);
        LocalDate monday = base.with(DayOfWeek.MONDAY);
        LocalDate friday = monday.plusDays(4);
        return buildPage(memberId, monday, friday);
    }

    private MealPageResponse buildPage(Long memberId, LocalDate from, LocalDate to) {
        boolean premium = mealQueryMapper.existsActivePremium(memberId);
        Long schoolId = mealQueryMapper.findMealSchoolId(memberId);

        // 팔로우한 학교가 없으면 빈 응답 (화면에서 "학교를 먼저 팔로우하세요" 안내)
        if(schoolId == null){
            return new MealPageResponse(null, null, from, to, premium, new ArrayList<>());
        }

        String schoolName = mealQueryMapper.findSchoolName(schoolId);
        List<MealDayResponse> days = mealQueryService.getMeals(schoolId,from,to);
        return new MealPageResponse(schoolId, schoolName, from, to, premium, days);
    }
}
