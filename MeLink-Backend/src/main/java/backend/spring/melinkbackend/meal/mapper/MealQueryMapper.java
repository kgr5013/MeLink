package backend.spring.melinkbackend.meal.mapper;

import backend.spring.melinkbackend.meal.dto.MealMenuAllergyRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

// 급식 조회 전용 Mapper (저장용 MealMapper와 분리)
@Mapper
public interface MealQueryMapper {

    // 학교·기간의 급식을 메뉴, 알레르기(한·베 이름)까지 한 번에 조회
    List<MealMenuAllergyRow> findMealsWithAllergies(@Param("schoolId") Long schoolId,
                                                    @Param("from") LocalDate from,
                                                    @Param("to") LocalDate to);
}