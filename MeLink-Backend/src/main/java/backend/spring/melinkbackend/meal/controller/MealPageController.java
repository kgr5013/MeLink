package backend.spring.melinkbackend.meal.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// 급식 화면:GET /meals -> templates/meal/list.html
// (데이터는 화면의 JS가 /api/meals/today, /api/meals/week로 가져옴)
@Controller
public class MealPageController {
    @GetMapping("/meals")
    public String mealPage(){
        return "meal/list";
    }
}
