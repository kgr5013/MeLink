package backend.spring.melinkbackend.alarm.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 급식 메뉴와 알레르기 (메뉴 1개에 알레르기가 여러 개면 여러 줄)
@Getter
@Setter
@NoArgsConstructor
public class AlarmMealMenu {

    private Long mealId;
    private Long mealItemId;
    private String menuNameKo;
    private String menuNameVi;
    private Integer allergyNumber;
    private String allergyNameKo;
    private String allergyNameVi;
}