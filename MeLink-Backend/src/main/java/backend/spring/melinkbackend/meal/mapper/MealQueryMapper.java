package backend.spring.melinkbackend.meal.mapper;

import backend.spring.melinkbackend.meal.dto.MealMenuAllergyRow;
import backend.spring.melinkbackend.meal.dto.MealSchoolOption;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface MealQueryMapper {

    List<MealMenuAllergyRow> findMealsWithAllergies(@Param("schoolId") Long schoolId,
                                                    @Param("from") LocalDate from,
                                                    @Param("to") LocalDate to);

    // 팔로우한 학교 목록 (대표 학교 먼저)
    List<MealSchoolOption> findFollowedSchools(@Param("memberId") Long memberId);

    boolean existsActivePremium(@Param("memberId") Long memberId);

    // 이 학교에 다니는 내 자녀들의 알레르기 값 (암호화된 그대로)
    List<String> findChildAllergyCodes(@Param("memberId") Long memberId,
                                       @Param("schoolId") Long schoolId);
}