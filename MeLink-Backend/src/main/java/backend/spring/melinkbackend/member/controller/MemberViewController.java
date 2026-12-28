package backend.spring.melinkbackend.member.controller;

import backend.spring.melinkbackend.member.security.AuthCookies;
import backend.spring.melinkbackend.member.security.GoogleIdentity;
import backend.spring.melinkbackend.member.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class MemberViewController {
    private final TokenService tokens;
    private final AuthCookies cookies;
    private final GoogleIdentity google;

    @GetMapping({"/onboarding", "/mypage"})
    public String children(HttpServletRequest request, Model model) {
        model.addAttribute("onboarding", request.getRequestURI().endsWith("/onboarding"));
        return "member/children";
    }

    @GetMapping("/find-id")
    public String findId() {
        return "member/find-id";
    }

    @GetMapping({"/login", "/signup", "/password-reset"})
    public String form(HttpServletRequest request, Model model, Principal principal) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (principal != null && !path.equals("/password-reset")) {
            return "redirect:/";
        }
        if (path.equals("/login") && !google.clientId().isBlank()) {
            model.addAttribute("googleClientId", google.clientId());
            model.addAttribute("googleNonce", google.start(request));
        }
        model.addAttribute("mode", path.equals("/password-reset") ? "reset" : path.substring(1));
        return "member/auth";
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request, HttpServletResponse response) {
        tokens.logout(cookies.read(request, "refreshToken"));
        cookies.clear(response);
        return "redirect:/";
    }
}
