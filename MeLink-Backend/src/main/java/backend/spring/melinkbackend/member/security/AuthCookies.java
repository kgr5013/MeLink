package backend.spring.melinkbackend.member.security;

import backend.spring.melinkbackend.member.service.TokenService.Tokens;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

@Component
@RequiredArgsConstructor
public class AuthCookies {
    private final LocaleResolver localeResolver;

    public void writeLogin(HttpServletRequest request, HttpServletResponse response, Tokens tokens) {
        write(response, tokens);
        Locale locale = "vi".equals(tokens.language()) ? Locale.forLanguageTag("vi") : Locale.KOREAN;
        localeResolver.setLocale(request, response, locale);
    }

    @Value("${jwt.access-expiration}")
    private long accessMillis;
    @Value("${jwt.refresh-expiration}")
    private long refreshMillis;
    @Value("${jwt.cookie-secure:true}")
    private boolean secure;

    public String read(HttpServletRequest request, String name) {
        var cookie = WebUtils.getCookie(request, name);
        return cookie == null ? null : cookie.getValue();
    }

    public void write(HttpServletResponse response, Tokens tokens) {
        set(response, "accessToken", tokens.access(), tokens.remember() ? accessMillis / 1000 : -1);
        if (tokens.refresh() != null) {
            set(response, "refreshToken", tokens.refresh(), tokens.remember() ? refreshMillis / 1000 : -1);
        }
    }

    public void clear(HttpServletResponse response) {
        set(response, "accessToken", "", 0);
        set(response, "refreshToken", "", 0);
    }

    private void set(HttpServletResponse response, String name, String value, long age) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value)
                .path("/").httpOnly(true).secure(secure).sameSite("Lax").maxAge(age).build().toString());
    }
}
