package backend.spring.melinkbackend.member.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.member.dto.ProfileDto.*;
import backend.spring.melinkbackend.member.security.AuthCookies;
import backend.spring.melinkbackend.member.service.ProfileService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members/me")
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService profiles;
    private final AuthCookies cookies;

    @GetMapping
    public ApiResponse<Profile> profile(@AuthenticationPrincipal(expression = "memberId") Long id) {
        return ApiResponse.success("프로필 조회", profiles.profile(id));
    }

    @PatchMapping
    public ApiResponse<Account> update(@AuthenticationPrincipal(expression = "memberId") Long id,
                                        @Valid @RequestBody Changes changes) {
        return ApiResponse.success("프로필 수정", profiles.update(id, changes));
    }

    @PostMapping("/withdraw")
    public ApiResponse<Void> withdraw(@AuthenticationPrincipal(expression = "memberId") Long id,
                                      @Valid @RequestBody Withdrawal request, HttpServletResponse response) {
        profiles.withdraw(id, request);
        cookies.clear(response);
        return ApiResponse.success("회원 탈퇴 완료", null);
    }
}
