package backend.spring.melinkbackend.meal.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MealItem {
    private Long mealItemId;
    private Long mealId;
    private String menuNameKo;
}
