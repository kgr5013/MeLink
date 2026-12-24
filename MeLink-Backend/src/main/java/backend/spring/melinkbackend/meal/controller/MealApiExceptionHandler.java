package backend.spring.melinkbackend.meal.controller;

import backend.spring.melinkbackend.meal.exception.MealPremiumRequiredException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// 급식 API(MealApiController)에서 난 예외만 처리
// 팀 공용 GlobalExceptionHandler보다 먼저 확인하도록 우선순위를 가장 높게 둠
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = MealApiController.class)
public class MealApiExceptionHandler {

    // 무료 회원의 주간 급식 요청 → 403 + 안내 문구 (화면에서 "유료 회원 전용" 표시)
    @ExceptionHandler(MealPremiumRequiredException.class)
    public ResponseEntity<Map<String, String>> handlePremiumRequired(MealPremiumRequiredException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("code", "PREMIUM_REQUIRED", "message", e.getMessage()));
    }
}