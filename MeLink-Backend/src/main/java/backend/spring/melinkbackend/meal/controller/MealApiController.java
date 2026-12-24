package backend.spring.melinkbackend.meal.controller;

import backend.spring.melinkbackend.meal.dto.MealPageResponse;
import backend.spring.melinkbackend.meal.service.MealViewService;
import backend.spring.melinkbackend.member.security.JwtFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/meals")
@RequiredArgsConstructor
public class MealApiController {

    private final MealViewService mealViewService;

    // 오늘 급식: GET /api/meals/today
    @GetMapping("/today")
    public MealPageResponse today(@AuthenticationPrincipal JwtFilter.Principal principal) {
        return mealViewService.getTodayMeals(memberId(principal));
    }

    // 주간 급식 (유료): GET /api/meals/week?date=2026-12-14
    // date가 없으면 이번 주, 있으면 그 날짜가 속한 주의 월~금
    @GetMapping("/week")
    public MealPageResponse week(@AuthenticationPrincipal JwtFilter.Principal principal,
                                 @RequestParam(required = false)
                                 @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return mealViewService.getWeekMeals(memberId(principal), date);
    }

    // JwtFilter가 넣어 준 로그인 정보에서 회원 ID 꺼내기 (비로그인이면 principal이 null)
    private Long memberId(JwtFilter.Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요해요.");
        }
        return principal.memberId();
    }
}