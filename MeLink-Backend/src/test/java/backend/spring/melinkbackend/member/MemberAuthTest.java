package backend.spring.melinkbackend.member;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

// MemberFlowTest에 없는 회원 항목을 확인한다. 설정은 MemberFlowTest의 것을 같이 쓴다(H2, 가짜 메일).
@SpringJUnitWebConfig(MemberFlowTest.Config.class)
@TestPropertySource(properties = {"jwt.secret=" + MemberAuthTest.SECRET,
        "jwt.access-expiration=1800000", "jwt.refresh-expiration=1209600000",
        "google.client-id=mock-client", "spring.mail.username=test@example.org"})
@Sql({"/member-schema.sql", "/db/admin/member-suspensions.sql"})
class MemberAuthTest {

    static final String SECRET = "only-for-local-tests-01234567890123456789";
    private static final String OTHER_SECRET = "another-key-for-forged-token-0123456789012";

    @Autowired
    private JavaMailSender mail;

    @MockitoBean
    private JwtDecoder decoder;

    private MockMvc mvc;
    private JdbcTemplate db;
    private Cookie csrfCookie;
    private String csrfHeader;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context, @Autowired DataSource source) throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        db = new JdbcTemplate(source);
        reset(mail);
        MockHttpServletResponse page = mvc.perform(get("/signup")).andReturn().getResponse();
        var meta = Pattern.compile("name=\"_csrf\" content=\"([^\"]+)").matcher(page.getContentAsString());
        assertTrue(meta.find());
        csrfCookie = page.getCookie("XSRF-TOKEN");
        csrfHeader = meta.group(1);
    }

    @Test
    @DisplayName("TEST-MEMBER-004 이미 쓰는 이메일과 닉네임은 사용할 수 없다")
    void duplicateEmailAndNickname() throws Exception {
        signup();

        api("nickname", "{\"nickname\":\"tester\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(false));
        api("code", "{\"email\":\"tester@gmail.com\",\"purpose\":\"SIGNUP\"}")
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TEST-MEMBER-012 미가입 이메일과 틀린 비밀번호는 같은 오류를 준다")
    void sameLoginError() throws Exception {
        signup();
        String message = "이메일 또는 비밀번호를 확인하세요.";

        login("nobody@gmail.com", "password1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(message));
        login("tester@gmail.com", "wrongPassword")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(message));
    }

    // 로그인 화면은 이미 로그인한 회원이면 홈으로 보낸다. 이걸로 인증 여부를 확인한다.
    @Test
    @DisplayName("TEST-MEMBER-015 유효한 Access Token이면 로그인한 회원으로 처리된다")
    void validAccessToken() throws Exception {
        Cookie access = signup().getCookie("accessToken");

        mvc.perform(get("/login").cookie(access)).andExpect(redirectedUrl("/"));
    }

    @Test
    @DisplayName("TEST-MEMBER-016 위조된 Access Token은 인증되지 않는다")
    void forgedAccessToken() throws Exception {
        signup();
        Cookie forged = accessToken(OTHER_SECRET, Instant.now().plusSeconds(600));

        mvc.perform(get("/login").cookie(forged)).andExpect(status().isOk());
        mvc.perform(get("/api/posts").cookie(forged)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TEST-MEMBER-019 Access Token이 만료돼도 Refresh Token이 유효하면 새로 발급하고 요청을 처리한다")
    void renewExpiredAccessToken() throws Exception {
        Cookie refresh = signup().getCookie("refreshToken");

        mvc.perform(get("/login").cookie(expiredAccessToken(), refresh))
                .andExpect(redirectedUrl("/"))
                .andExpect(cookie().exists("accessToken"));
    }

    @Test
    @DisplayName("TEST-MEMBER-020 두 토큰 모두 쓸 수 없으면 쿠키를 지우고 로그인을 요구한다")
    void rejectWhenBothTokensInvalid() throws Exception {
        Cookie refresh = signup().getCookie("refreshToken");
        db.update("DELETE FROM refresh_tokens");

        mvc.perform(get("/mypage").accept("text/html").cookie(expiredAccessToken(), refresh))
                .andExpect(redirectedUrl("/login?next=%2Fmypage"))
                .andExpect(cookie().maxAge("accessToken", 0))
                .andExpect(cookie().maxAge("refreshToken", 0));
        mvc.perform(get("/api/posts").cookie(expiredAccessToken(), refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TEST-MEMBER-023 재설정 안내는 같지만 메일은 가입된 이메일에만 보낸다")
    void resetCodeOnlyForMember() throws Exception {
        signup();
        clearInvocations(mail);
        String message = "가입한 주소라면 인증 메일이 발송됩니다.";

        api("code", "{\"email\":\"nobody@gmail.com\",\"purpose\":\"RESET\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(message));
        verify(mail, never()).send(any(SimpleMailMessage.class));

        api("code", "{\"email\":\"tester@gmail.com\",\"purpose\":\"RESET\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(message));
        verify(mail).send(any(SimpleMailMessage.class));
    }

    // tester@gmail.com / tester / password1로 가입하고, 토큰 쿠키가 담긴 응답을 돌려준다.
    private MockHttpServletResponse signup() throws Exception {
        api("code", "{\"email\":\"tester@gmail.com\",\"purpose\":\"SIGNUP\"}").andExpect(status().isOk());
        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        var code = Pattern.compile("[0-9]{6}").matcher(captor.getValue().getText());
        assertTrue(code.find());
        return api("signup", """
                {"email":"tester@gmail.com","nickname":"tester","password":"password1",
                 "confirm":"password1","code":"%s","agreed":true}
                """.formatted(code.group())).andExpect(status().isOk()).andReturn().getResponse();
    }

    private ResultActions login(String email, String password) throws Exception {
        return api("login", """
                {"email":"%s","password":"%s","remember":true}
                """.formatted(email, password));
    }

    private ResultActions api(String path, String json) throws Exception {
        return mvc.perform(post("/api/auth/" + path)
                .cookie(csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                .contentType("application/json").content(json));
    }

    private Cookie expiredAccessToken() {
        return accessToken(SECRET, Instant.now().minusSeconds(60));
    }

    // 실제 로그인 세션과 연결된 Access Token을 원하는 키와 만료 시각으로 만든다.
    private Cookie accessToken(String secret, Instant expiration) {
        Long memberId = db.queryForObject("SELECT member_id FROM members", Long.class);
        String session = db.query("SELECT refresh_token FROM refresh_tokens",
                rs -> rs.next() ? rs.getString(1) : "none");
        String token = Jwts.builder().subject(String.valueOf(memberId))
                .claim("type", "access").claim("session", session)
                .expiration(Date.from(expiration))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
        return new Cookie("accessToken", token);
    }
}
