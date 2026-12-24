package backend.spring.melinkbackend.meal.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class SchoolMeal {
    private Long mealId;
    private Long schoolId;
    private LocalDate mealDate;
    private String mealType;
    private BigDecimal calories;
    private String menuDescription;
}
