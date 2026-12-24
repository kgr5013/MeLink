package backend.spring.melinkbackend.meal.exception;

// 무료 회원이 주간 급식을 요청했을 때 던지는 예외
public class MealPremiumRequiredException extends RuntimeException{
    public MealPremiumRequiredException(){
        super("주간 급식 유료 회원만 볼 수 있어요.");
    }
}
