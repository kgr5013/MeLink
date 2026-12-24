package backend.spring.melinkbackend.member.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.member.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.LocaleResolver;

@RestController
@RequestMapping("/api/members/me")
@RequiredArgsConstructor
public class MemberSettingController {
    private final MemberService members;
    private final LocaleResolver localeResolver;

    public record LanguageRequest(String language) {}

    @GetMapping("/language")
    public ApiResponse<String> getLanguage(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("언어 조회 성공", members.getLanguage(memberId));
    }

    @PatchMapping("/language")
    public ApiResponse<String> updateLanguage(
            @AuthenticationPrincipal(expression = "memberId") Long memberId,
            @RequestBody LanguageRequest request,
            HttpServletRequest httpRequest, HttpServletResponse response) {
        members.updateLanguage(memberId, request.language());
        localeResolver.setLocale(httpRequest, response, Locale.forLanguageTag(request.language()));
        return ApiResponse.success("언어 변경 성공", request.language());
    }
}
