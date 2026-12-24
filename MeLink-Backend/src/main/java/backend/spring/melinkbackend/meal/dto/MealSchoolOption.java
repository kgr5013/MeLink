package backend.spring.melinkbackend.meal.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 학교 선택 드롭다운에 들어가는 팔로우 학교 1개
@Getter
@Setter
@NoArgsConstructor
public class MealSchoolOption {
    private Long schoolId;
    private String schoolName;
    private Boolean representative;
}