package backend.spring.melinkbackend.common.config;

import backend.spring.melinkbackend.member.security.AuthCookies;
import backend.spring.melinkbackend.member.security.JwtFilter;
import backend.spring.melinkbackend.member.service.TokenService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

    @Bean
    public JwtDecoder googleJwtDecoder() {
        return NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, TokenService tokens,
                                                   AuthCookies cookies) throws Exception {
        http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // JwtFilter가 요청마다 인증을 넣어서, 기본 설정이면 매 요청 CSRF 쿠키가 지워짐 → 교체 동작 끔
                .csrf(csrf -> csrf
                        .csrfTokenRepository(new CookieCsrfTokenRepository())
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
                .logout(logout -> logout.disable())
                // JWT 복원을 새 세션 로그인으로 처리해 매 요청마다 CSRF 쿠키를 지우지 않도록 한다.
                .addFilterBefore(new JwtFilter(tokens, cookies), AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        // SSE(실시간 알림) 연결이 끝날 때 생기는 내부 재처리 요청과 에러 페이지 요청은 통과
                        // 처음 요청에서 이미 인증을 거쳤기 때문에 다시 막을 필요 없음
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/error").permitAll()
                        // 프로메테우스 수집용. 배포할 때만 켜지고, 밖으로 열지 않은 8081 포트로만 나간다
                        .requestMatchers(HttpMethod.GET, "/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.POST, "/logout", "/api/auth/login", "/api/auth/signup",
                                "/api/auth/code", "/api/auth/nickname", "/api/auth/reset",
                                "/api/auth/id-codes", "/api/auth/ids", "/api/auth/google",
                                "/api/auth/logout", "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/signup", "/login", "/password-reset", "/schools",
                                "/find-id", "/subscription", "/api/schools", "/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            if ("GET".equals(request.getMethod()) && !request.getRequestURI().startsWith("/api/")
                                    && String.valueOf(request.getHeader("Accept")).contains("text/html")) {
                                String query = request.getQueryString();
                                String next = request.getRequestURI() + (query == null ? "" : "?" + query);
                                response.sendRedirect("/login?next=" + java.net.URLEncoder.encode(
                                        next, java.nio.charset.StandardCharsets.UTF_8));
                            } else {
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED).commence(request, response, exception);
                            }
                        })
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}