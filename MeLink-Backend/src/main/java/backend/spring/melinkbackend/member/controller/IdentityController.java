package backend.spring.melinkbackend.member.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.member.dto.AuthRequest.Check;
import backend.spring.melinkbackend.member.dto.GoogleLoginDto;
import backend.spring.melinkbackend.member.dto.IdRecoveryDto;
import backend.spring.melinkbackend.member.security.AuthCookies;
import backend.spring.melinkbackend.member.security.GoogleIdentity;
import backend.spring.melinkbackend.member.service.GoogleLoginService;
import backend.spring.melinkbackend.member.service.VerificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class IdentityController {
    private final VerificationService verification;
    private final GoogleIdentity google;
    private final GoogleLoginService googleLogin;
    private final AuthCookies cookies;

    @PostMapping("/id-codes")
    public ApiResponse<Void> sendCode(@Valid @RequestBody Check input) {
        verification.sendIdCode(input.nickname());
        return ApiResponse.success("일치하는 계정이 있다면 가입한 이메일로 인증 코드를 보냈습니다.", null);
    }

    @PostMapping("/ids")
    public ApiResponse<String> recover(@Valid @RequestBody IdRecoveryDto input) {
        return ApiResponse.success("아이디 확인 완료", verification.recoverEmail(input.nickname(), input.code()));
    }

    @PostMapping("/google")
    public ApiResponse<Boolean> login(@Valid @RequestBody GoogleLoginDto input, HttpServletRequest request,
                                      HttpServletResponse response) {
        String email = google.verifiedEmail(request, input.credential());
        var result = googleLogin.login(email, input);
        if (result.isEmpty()) {
            return ApiResponse.success("닉네임과 필수 약관 동의가 필요합니다.", false);
        }
        google.finish(request);
        cookies.writeLogin(request, response, result.get());
        return ApiResponse.success("로그인했습니다.", true);
    }
}
