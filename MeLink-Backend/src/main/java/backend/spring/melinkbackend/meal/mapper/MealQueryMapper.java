package backend.spring.melinkbackend.meal.mapper;

import backend.spring.melinkbackend.meal.dto.MealMenuAllergyRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

// 급식 조회 전용 Mapper (저장용 MealMapper와 분리)
@Mapper
public interface MealQueryMapper {

    // 학교·기간의 급식을 메뉴, 알레르기(한국어·베트남어 이름)까지 한 번에 조회
    List<MealMenuAllergyRow> findMealsWithAllergies(@Param("schoolId") Long schoolId,
                                                    @Param("from") LocalDate from,
                                                    @Param("to") LocalDate to);

    // 회원의 급식 학교 ID: 대표 학교 -> 없으면 가장 먼저 팔로우한 학교 -> 없으면 null
    Long findMealSchoolId(@Param("memberId") Long memberId);

    // 학교 이름
    String findSchoolName(@Param("schoolId") Long schoolId);

    // 유료 구독 중인지 (price > 0, ACTIVE, 종료일 안 지남)
    boolean existsActivePremium(@Param("memberId") Long memberId);
}