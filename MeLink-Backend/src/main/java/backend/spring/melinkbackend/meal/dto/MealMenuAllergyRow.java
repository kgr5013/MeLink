package backend.spring.melinkbackend.meal.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

// 급식 + 메뉴 + 알레르기를 JOIN한 결과 한 줄
@Getter
@Setter
@NoArgsConstructor
public class MealMenuAllergyRow {
    private Long mealId;
    private LocalDate mealDate;
    private String mealType;
    private BigDecimal calories;
    private Boolean noMeal;

    private Long mealItemId;
    private String menuNameKo;
    private String menuNameVi;
    private String ingredientDescriptionKo;
    private String ingredientDescriptionVi;

    private Integer allergyNumber;
    private String allergyNameKo;
    private String allergyNameVi;
}