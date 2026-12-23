package backend.spring.melinkbackend.member.controller;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.member.dto.AuthRequest.*;
import backend.spring.melinkbackend.member.security.AuthCookies;
import backend.spring.melinkbackend.member.service.MemberService;
import backend.spring.melinkbackend.member.service.TokenService;
import backend.spring.melinkbackend.member.service.VerificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class MemberController {
    private final MemberService members;
    private final VerificationService verification;
    private final TokenService tokens;
    private final AuthCookies cookies;

    @PostMapping("/nickname")
    public ApiResponse<Boolean> nickname(@Valid @RequestBody Check request) {
        return ApiResponse.success("닉네임 확인", members.available(request.nickname()));
    }

    @PostMapping("/code")
    public ApiResponse<Void> code(@Valid @RequestBody Address request) {
        verification.send(request);
        return ApiResponse.success(request.purpose() == Purpose.RESET
                ? "가입한 주소라면 인증 메일이 발송됩니다." : "인증 메일을 보냈습니다.", null);
    }

    @PostMapping("/signup")
    public ApiResponse<Void> signup(@Valid @RequestBody Registration request, HttpServletResponse response) {
        cookies.write(response, members.signup(request));
        return ApiResponse.success("가입이 완료되었습니다.", null);
    }

    @PostMapping("/login")
    public ApiResponse<Void> login(@Valid @RequestBody Credentials request, HttpServletRequest httpRequest,
                                   HttpServletResponse response) {
        cookies.writeLogin(httpRequest, response, members.login(request));
        return ApiResponse.success("로그인했습니다.", null);
    }

    @PostMapping("/refresh")
    public ApiResponse<Void> refresh(HttpServletRequest request, HttpServletResponse response) {
        var renewed = tokens.refresh(cookies.read(request, "refreshToken"));
        if (renewed == null) {
            cookies.clear(response);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        cookies.write(response, renewed);
        return ApiResponse.success("인증을 갱신했습니다.", null);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        tokens.logout(cookies.read(request, "refreshToken"));
        cookies.clear(response);
        return ApiResponse.success("로그아웃했습니다.", null);
    }

    @PostMapping("/reset")
    public ApiResponse<Void> reset(@Valid @RequestBody Reset request) {
        members.reset(request);
        return ApiResponse.success("비밀번호가 변경되었습니다. 다시 로그인하세요.", null);
    }
}
