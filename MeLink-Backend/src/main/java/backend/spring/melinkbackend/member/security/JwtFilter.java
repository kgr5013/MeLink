package backend.spring.melinkbackend.member.security;

import backend.spring.melinkbackend.member.service.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    public record Principal(Long memberId, String nickname) {
        public Long getMemberId() {
            return memberId;
        }
    }

    private final TokenService tokens;
    private final AuthCookies cookies;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String access = cookies.read(request, "accessToken");
        var member = access == null ? null : tokens.authenticate(access);
        String refresh = cookies.read(request, "refreshToken");
        // 화면 이동과 API 호출 모두 원래 요청을 처리하기 전에 만료된 세션을 갱신한다.
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (member == null && refresh != null && !path.startsWith("/api/auth/")
                && !path.equals("/logout")) {
            var renewed = tokens.refresh(refresh);
            if (renewed != null) {
                cookies.write(response, renewed);
                member = tokens.authenticate(renewed.access());
            } else {
                log.debug("만료되었거나 폐기된 세션이라 로그인 쿠키를 지웁니다. path={}", path);
                cookies.clear(response);
            }
        }
        if (member != null) {
            String role = "ADMIN".equals(member.getRole()) ? "ROLE_ADMIN" : "ROLE_USER";
            var principal = new Principal(member.getMemberId(), member.getNickname());
            var authentication = UsernamePasswordAuthenticationToken.authenticated(
                    principal, null, List.of(new SimpleGrantedAuthority(role)));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        chain.doFilter(request, response);
    }
}
