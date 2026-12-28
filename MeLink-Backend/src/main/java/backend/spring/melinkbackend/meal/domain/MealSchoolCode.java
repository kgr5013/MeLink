package backend.spring.melinkbackend.meal.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 나이스 조회에 필요한 학교 코드
@Getter
@Setter
@NoArgsConstructor
public class MealSchoolCode {
    private Long schoolId;
    private String officeCode;
    private String schoolCode;
}
