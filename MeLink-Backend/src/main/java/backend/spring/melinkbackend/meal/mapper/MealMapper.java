package backend.spring.melinkbackend.meal.mapper;

import backend.spring.melinkbackend.meal.domain.MealItem;
import backend.spring.melinkbackend.meal.domain.MealSchoolCode;
import backend.spring.melinkbackend.meal.domain.SchoolMeal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface MealMapper {

    MealSchoolCode findSchoolCode(Long schoolId);

    List<Long> findFollowedSchoolIds();

    void upsertSchoolMeal(SchoolMeal meal);

    Long findMealId(@Param("schoolId") Long schoolId,
                    @Param("mealDate") LocalDate mealDate,
                    @Param("mealType") String mealType);

    void deleteMealItems(Long mealId);

    void insertMealItem(MealItem item);

    void insertMealItemAllergies(@Param("mealItemId") Long mealItemId,
                                 @Param("allergyNumbers") List<Integer> allergyNumbers);
}