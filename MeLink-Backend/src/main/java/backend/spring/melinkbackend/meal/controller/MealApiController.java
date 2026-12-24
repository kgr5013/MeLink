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

    @GetMapping({"/day", "/today"})
    public MealPageResponse day(@AuthenticationPrincipal JwtFilter.Principal principal,
                                @RequestParam(required = false) Long schoolId,
                                @RequestParam(required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return mealViewService.getDayMeals(memberId(principal), schoolId, date);
    }

    @GetMapping("/week")
    public MealPageResponse week(@AuthenticationPrincipal JwtFilter.Principal principal,
                                 @RequestParam(required = false) Long schoolId,
                                 @RequestParam(required = false)
                                 @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return mealViewService.getWeekMeals(memberId(principal), schoolId, date);
    }

    private Long memberId(JwtFilter.Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요해요.");
        }
        return principal.memberId();
    }
}