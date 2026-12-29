package backend.spring.melinkbackend.member;

import backend.spring.melinkbackend.alarm.service.AlarmNotifyService;
import backend.spring.melinkbackend.common.crypto.AllergyCipher;
import backend.spring.melinkbackend.meal.service.MealAllergyCodeParser;
import backend.spring.melinkbackend.meal.mapper.MealQueryMapper;
import backend.spring.melinkbackend.alarm.mapper.AlarmScheduleMapper;
import backend.spring.melinkbackend.alarm.dto.AlarmMealMenu;
import backend.spring.melinkbackend.alarm.service.AlarmScheduleService;
import backend.spring.melinkbackend.alarm.service.AlarmService;
import java.util.List;
import java.time.LocalDate;
import backend.spring.melinkbackend.common.config.GlobalModelAdvice;
import backend.spring.melinkbackend.common.config.LocaleConfig;
import backend.spring.melinkbackend.common.config.SecurityConfig;
import backend.spring.melinkbackend.common.exception.GlobalExceptionHandler;
import backend.spring.melinkbackend.member.mapper.MemberMapper;
import backend.spring.melinkbackend.school.controller.SchoolController;
import backend.spring.melinkbackend.school.service.SchoolService;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import backend.spring.melinkbackend.school.mapper.SchoolMapper;
import backend.spring.melinkbackend.post.mapper.PostMapper;
import backend.spring.melinkbackend.post.service.PostService;
import backend.spring.melinkbackend.social.mapper.SocialMapper;
import backend.spring.melinkbackend.social.service.CommentService;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import javax.sql.DataSource;
import java.util.regex.Pattern;
import nz.net.ultraq.thymeleaf.layoutdialect.LayoutDialect;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.extras.springsecurity6.dialect.SpringSecurityDialect;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(MemberFlowTest.Config.class)
@TestPropertySource(properties = {"app.allergy-key=only-for-h2-allergy-tests-1234567890", "jwt.secret=only-for-local-tests-01234567890123456789",
        "jwt.access-expiration=1800000", "jwt.refresh-expiration=1209600000",
        "google.client-id=mock-client", "spring.mail.username=test@example.org"})
@Sql({"/member-schema.sql", "/db/admin/member-suspensions.sql"})
class MemberFlowTest {
    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @EnableTransactionManagement
    @MapperScan(basePackageClasses = {MemberMapper.class, SchoolMapper.class, PostMapper.class,
            SocialMapper.class, backend.spring.melinkbackend.admin.mapper.AdminMemberMapper.class})
    @ComponentScan({"backend.spring.melinkbackend.member.service", "backend.spring.melinkbackend.member.security",
            "backend.spring.melinkbackend.member.controller", "backend.spring.melinkbackend.admin"})
    @Import({AllergyCipher.class, MealAllergyCodeParser.class, SecurityConfig.class, LocaleConfig.class, GlobalModelAdvice.class, GlobalExceptionHandler.class,
            SchoolController.class, SchoolFollowService.class, PostService.class, CommentService.class})
    static class Config {
        @Bean
        ResourceBundleMessageSource messageSource() {
            var messages = new ResourceBundleMessageSource();
            messages.setBasename("messages");
            messages.setDefaultEncoding("UTF-8");
            return messages;
        }

        @Bean
        AlarmNotifyService alarmNotifyService() {
            return mock(AlarmNotifyService.class);
        }

        @Bean
        backend.spring.melinkbackend.payment.service.PaymentService paymentService() {
            return mock(backend.spring.melinkbackend.payment.service.PaymentService.class);
        }

        @Bean
        SchoolService schoolService() {
            return mock(SchoolService.class);
        }

        @Bean
        DataSource dataSource() {
            return new DriverManagerDataSource("jdbc:h2:mem:member;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        }

        @Bean
        DataSourceTransactionManager transactionManager(DataSource db) {
            return new DataSourceTransactionManager(db);
        }

        @Bean
        SqlSessionFactory sqlSessionFactory(DataSource db) throws Exception {
            var factory = new SqlSessionFactoryBean();
            factory.setDataSource(db);
            factory.setMapperLocations(new ClassPathResource("mapper/member/MemberMapper.xml"),
                    new ClassPathResource("mapper/member/ChildMapper.xml"),
                    new ClassPathResource("mapper/member/AllergyMapper.xml"),
                    new ClassPathResource("mapper/meal/MealQueryMapper.xml"),
                    new ClassPathResource("mapper/alarm/AlarmScheduleMapper.xml"),
                    new ClassPathResource("mapper/member/ProfileMapper.xml"),
                    new ClassPathResource("mapper/school/SchoolMapper.xml"),
                    new ClassPathResource("mapper/post/PostMapper.xml"),
                    new ClassPathResource("mapper/social/SocialMapper.xml"),
                    new ClassPathResource("mapper/admin/ModerationMapper.xml"),
                    new ClassPathResource("mapper/admin/AdminMemberMapper.xml"));
            var config = new org.apache.ibatis.session.Configuration();
            config.setMapUnderscoreToCamelCase(true);
            factory.setConfiguration(config);
            return factory.getObject();
        }

        @Bean
        JavaMailSender mail() {
            return mock(JavaMailSender.class);
        }

        @Bean
        SpringResourceTemplateResolver templates() {
            var resolver = new SpringResourceTemplateResolver();
            resolver.setPrefix("classpath:/templates/");
            resolver.setSuffix(".html");
            resolver.setCharacterEncoding("UTF-8");
            return resolver;
        }

        @Bean
        SpringTemplateEngine engine(SpringResourceTemplateResolver resolver) {
            var engine = new SpringTemplateEngine();
            engine.setTemplateResolver(resolver);
            engine.addDialect(new LayoutDialect());
            engine.addDialect(new SpringSecurityDialect());
            return engine;
        }

        @Bean
        ThymeleafViewResolver views(SpringTemplateEngine engine) {
            var views = new ThymeleafViewResolver();
            views.setTemplateEngine(engine);
            views.setCharacterEncoding("UTF-8");
            return views;
        }
    }

    @Autowired JavaMailSender mail;
    private MockMvc mvc;
    private JdbcTemplate db;
    @MockitoBean
    private JwtDecoder decoder;
    private Cookie csrfCookie;
    private String csrfHeader;
    private static final String LOGIN = """
            {"email":"tester@gmail.com","password":"password1","remember":true}
            """;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context, @Autowired DataSource source) throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        db = new JdbcTemplate(source);
        reset(mail);
        var page = mvc.perform(get("/signup")).andReturn().getResponse();
        var meta = Pattern.compile("name=\"_csrf\" content=\"([^\"]+)").matcher(page.getContentAsString());
        assertTrue(meta.find());
        csrfCookie = page.getCookie("XSRF-TOKEN");
        assertNotNull(csrfCookie);
        csrfHeader = meta.group(1);
    }

    private ResultActions api(String url, String json, Cookie... cookies) throws Exception {
        var request = post("/api/auth/" + url).cookie(csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                .contentType("application/json").content(json);
        if (cookies.length > 0) request.cookie(cookies);
        return mvc.perform(request);
    }

    private String send(String purpose) throws Exception {
        clearInvocations(mail);
        api("code", """
                {"email":"tester@gmail.com","purpose":"%s"}
                """.formatted(purpose)).andExpect(status().isOk());
        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        var match = Pattern.compile("[0-9]{6}").matcher(captor.getValue().getText());
        assertTrue(match.find());
        return match.group();
    }

    private static final String CHILDREN = "/api/members/me/children";

    private ResultActions saveChild(Cookie access, Long id, int school, int grade) throws Exception {
        var request = id == null ? post(CHILDREN) : patch(CHILDREN + "/" + id);
        return mvc.perform(request.cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                .contentType("application/json").content("""
                    {"childName":"별이","schoolId":%d,"grade":%d}
                    """.formatted(school, grade)));
    }

    @Test
    @Sql({"/member-schema.sql", "/db/admin/member-suspensions.sql", "/child-fixture.sql"})
    void freeChildLimitAndOwnership() throws Exception {
        mvc.perform(get(CHILDREN)).andExpect(status().isUnauthorized());
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        for (String path : new String[]{"/onboarding", "/mypage"}) {
            mvc.perform(get(path).cookie(access, new Cookie("language", "vi")))
                    .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Thông tin con")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("??child."))));
        }
        saveChild(access, null, 3, 1).andExpect(status().isBadRequest());
        saveChild(access, null, 1, 7).andExpect(status().isBadRequest());
        saveChild(access, null, 1, 1).andExpect(status().isOk()).andExpect(jsonPath("$.data.children[0].grade").value(1));
        saveChild(access, null, 2, 2).andExpect(status().isForbidden());
        saveChild(access, 1L, 2, 6).andExpect(status().isOk()).andExpect(jsonPath("$.data.children[0].schoolId").value(2));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM school_follows", Integer.class));
        db.update("UPDATE children SET member_id=999");
        saveChild(access, 1L, 1, 3).andExpect(status().isNotFound());
        mvc.perform(get(CHILDREN).cookie(access)).andExpect(jsonPath("$.data.children").isEmpty());
    }

    @Test
    @Sql({"/member-schema.sql", "/db/admin/member-suspensions.sql", "/child-fixture.sql"})
    void premiumChildrenFollowDistinctSchools() throws Exception {
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        db.update("INSERT INTO subscriptions SELECT member_id, 1, 'ACTIVE', DATEADD('DAY', 1, CURRENT_TIMESTAMP) FROM members");
        saveChild(access, null, 1, 1).andExpect(status().isOk());
        saveChild(access, null, 1, 3).andExpect(status().isOk()).andExpect(jsonPath("$.data.children.length()").value(2));
        saveChild(access, 2L, 2, 4).andExpect(status().isOk());
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM school_follows", Integer.class));
        assertEquals(1, db.queryForObject("SELECT school_id FROM school_follows WHERE is_representative", Integer.class));
    }

    private ResultActions signup(String code) throws Exception {
        return api("signup", """
                {"email":"tester@gmail.com","nickname":"tester","password":"password1",
                 "confirm":"password1","code":"%s","agreed":true}
                """.formatted(code));
    }

    @Test
    void memberLanguageIsSavedAndSetsCookie() throws Exception {
        String path = "/api/members/me/language";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        Cookie access = signup(send("SIGNUP")).andExpect(status().isOk())
                .andReturn().getResponse().getCookie("accessToken");
        mvc.perform(get(path).cookie(access)).andExpect(jsonPath("$.data").value("ko"));
        mvc.perform(patch(path).cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                        .contentType("application/json").content("{\"language\":\"vi\"}"))
                .andExpect(status().isOk()).andExpect(cookie().value("language", "vi"));
        mvc.perform(patch(path).cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                        .contentType("application/json").content("{\"language\":\"en\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(path).cookie(access)).andExpect(jsonPath("$.data").value("vi"));
        api("login", LOGIN, new Cookie("language", "ko")).andExpect(status().isOk())
                .andExpect(cookie().value("language", "vi"));
    }

    @Test
    void authPagesRenderBothLanguages() throws Exception {
        String[][] pages = {
                {"/login", "로그인", "Đăng nhập"},
                {"/signup", "회원가입", "Đăng ký"},
                {"/password-reset", "비밀번호 재설정", "Đặt lại mật khẩu"},
                {"/find-id", "아이디 찾기", "Tìm email đăng nhập"}
        };
        for (String[] page : pages) {
            for (String lang : new String[]{"ko", "vi"}) {
                String html = mvc.perform(get(page[0]).cookie(new Cookie("language", lang)))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
                assertTrue(html.contains("<h1>" + page[lang.equals("ko") ? 1 : 2] + "</h1>"), page[0]);
                assertTrue(html.contains("data-resend=\"" + (lang.equals("ko") ? "재발송" : "Gửi lại") + "\""));
                assertFalse(html.contains("??member."));
            }
        }
    }

    @Test
    void formsRenderWithCsrf() throws Exception {
        for (String path : new String[]{"/signup", "/password-reset", "/login"}) {
            var response = mvc.perform(get(path)).andExpect(status().isOk()).andReturn().getResponse();
            assertTrue(response.getContentAsString().contains("name=\"_csrf\""));
            assertTrue(response.getContentAsString().contains("id=\"auth\""));
        }
    }

    @Test
    void signupLoginRefreshLogoutAndReset() throws Exception {
        String code = send("SIGNUP");
        signup(code.equals("999999") ? "000000" : "999999").andExpect(status().isBadRequest());
        var response = signup(code).andExpect(status().isOk()).andReturn().getResponse();
        var refresh = response.getCookie("refreshToken");
        var access = response.getCookie("accessToken");
        assertTrue(refresh.isHttpOnly() && access.getSecure());
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM member_consents", Integer.class));
        assertNotEquals("password1", db.queryForObject("SELECT password_hash FROM members", String.class));
        signup(code).andExpect(status().isConflict());
        api("refresh", "{}", refresh).andExpect(status().isOk()).andExpect(cookie().exists("accessToken"));
        mvc.perform(get("/login").cookie(refresh)).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(cookie().exists("accessToken"));
        api("logout", "{}", refresh).andExpect(status().isOk()).andExpect(cookie().maxAge("accessToken", 0));
        api("refresh", "{}", refresh).andExpect(status().isUnauthorized());
        mvc.perform(get("/mypage").cookie(access)).andExpect(status().isUnauthorized());
        var login = api("login", LOGIN).andExpect(status().isOk()).andReturn().getResponse();
        assertTrue(login.getCookie("refreshToken").getMaxAge() > 0);
        String reset = """
                {"email":"tester@gmail.com","code":"%s","password":"newPassword","confirm":"newPassword"}
                """.formatted(send("RESET"));
        api("reset", reset).andExpect(status().isOk());
        api("reset", reset).andExpect(status().isBadRequest());
        api("refresh", "{}", login.getCookie("refreshToken")).andExpect(status().isUnauthorized());
        api("login", LOGIN).andExpect(status().isUnauthorized());
        api("login", LOGIN.replace("password1", "newPassword")).andExpect(status().isOk());
    }

    @Test
    void realCsrfHeaderFromSignupPage() throws Exception {
        var page = mvc.perform(get("/signup")).andReturn().getResponse();
        var meta = Pattern.compile("name=\"_csrf\" content=\"([^\"]+)").matcher(page.getContentAsString());
        assertTrue(meta.find());
        mvc.perform(post("/api/auth/nickname").contentType("application/json")
                        .cookie(page.getCookie("XSRF-TOKEN")).header("X-XSRF-TOKEN", meta.group(1))
                        .content("{\"nickname\":\"tester\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void invalidAndExpiredCodes() throws Exception {
        api("code", """
                {"email":"test@example.org","purpose":"SIGNUP"}
                """).andExpect(status().isBadRequest());
        String code = send("SIGNUP");
        db.update("UPDATE email_verifications SET expires_at = TIMESTAMP '2000-01-01 00:00:00'");
        signup(code).andExpect(status().isBadRequest());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM members", Integer.class));
    }

    @Test
    void publicSchoolSearchWithAndWithoutAccessToken(@Autowired SchoolService schools) throws Exception {
        mvc.perform(get("/api/schools")).andExpect(status().isOk());
        verify(schools).searchSchools(null, null, 0, null);
        var response = signup(send("SIGNUP")).andExpect(status().isOk()).andReturn().getResponse();
        mvc.perform(get("/api/schools").cookie(response.getCookie("accessToken"))).andExpect(status().isOk());
        verify(schools).searchSchools(null, 1L, 0, null);
    }

    @Test
    void idRecoveryRequiresOneTimeCode() throws Exception {
        mvc.perform(get("/find-id")).andExpect(status().isOk());
        signup(send("SIGNUP")).andExpect(status().isOk());
        clearInvocations(mail);
        String nickname = "{\"nickname\":\"tester\"}";
        var unknown = api("id-codes", nickname.replace("tester", "unknown")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        verifyNoInteractions(mail);
        var known = api("id-codes", nickname).andExpect(status().isOk()).andReturn().getResponse();
        assertEquals(unknown, known.getContentAsString());
        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        var match = Pattern.compile("[0-9]{6}").matcher(captor.getValue().getText());
        assertTrue(match.find());
        String body = """
                {"nickname":"tester","code":"%s"}
                """.formatted(match.group());
        api("ids", body).andExpect(status().isOk()).andExpect(jsonPath("$.data").value("tester@gmail.com"));
        api("ids", body).andExpect(status().isBadRequest());
    }

    private MockHttpSession googlePage(String audience, boolean verified) throws Exception {
        var page = mvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        var match = Pattern.compile("data-nonce=\"([^\"]+)").matcher(page.getResponse().getContentAsString());
        assertTrue(match.find());
        var jwt = Jwt.withTokenValue("test-credential").header("alg", "RS256")
                .issuer("https://accounts.google.com").subject("google-id")
                .audience(java.util.List.of(audience)).claim("email_verified", verified)
                .claim("email", "tester@gmail.com").claim("nonce", match.group(1))
                .expiresAt(Instant.now().plusSeconds(300)).build();
        when(decoder.decode("test-credential")).thenReturn(jwt);
        return (MockHttpSession) page.getRequest().getSession(false);
    }

    private ResultActions google(MockHttpSession session, boolean join) throws Exception {
        String extra = join ? ",\"nickname\":\"tester\",\"terms\":true,\"privacy\":true" : "";
        return mvc.perform(post("/api/auth/google").session(session).cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfHeader).contentType("application/json")
                .content("{\"credential\":\"test-credential\"" + extra + "}"));
    }

    @Test
    void googleSignupLoginAndReplay() throws Exception {
        var session = googlePage("mock-client", true);
        google(session, false).andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false))
                .andExpect(cookie().doesNotExist("accessToken"));
        google(session, true).andExpect(status().isOk()).andExpect(cookie().exists("accessToken"));
        google(session, false).andExpect(status().isUnauthorized());
        db.update("UPDATE members SET language = 'vi'");
        google(googlePage("mock-client", true), false).andExpect(status().isOk())
                .andExpect(cookie().value("language", "vi"))
                .andExpect(cookie().exists("refreshToken"));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM members", Integer.class));
        db.update("UPDATE members SET status='SUSPENDED'");
        google(googlePage("mock-client", true), false).andExpect(status().isForbidden());
    }

    @Test
    void googleRejectsUnverifiedEmailAndWrongAudience() throws Exception {
        google(googlePage("mock-client", false), true).andExpect(status().isUnauthorized());
        google(googlePage("other-client", true), true).andExpect(status().isUnauthorized());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM members", Integer.class));
    }

    @Test
    void blankDedicatedKeyUsesCommonKey() {
        var cipher = new backend.spring.melinkbackend.common.crypto.AllergyCipher(" ", "only-for-h2-allergy-tests-1234567890");
        var codes = java.util.List.of(1, 19);
        assertEquals(codes, cipher.decrypt(1, cipher.encrypt(1, codes)));
        assertEquals(false, new backend.spring.melinkbackend.common.crypto.AllergyCipher("", "").configured());
    }

    @Test
    void adminReviewBothTypes() throws Exception {
        Cookie admin = moderationAdmin();
        mvc.perform(get("/admin/review").cookie(admin)).andExpect(status().isOk());
        for (String type : java.util.List.of("NOTICE", "MEAL_ITEM")) {
            String path = "/api/admin/review";
            mvc.perform(get(path).param("type", type).cookie(admin)).andExpect(jsonPath("$.data.items[0].id").value(1));
            for (int i = 0; i < 2; i++) {
                mvc.perform(patch(path + "/1").param("type", type).cookie(admin, csrfCookie)
                    .header("X-XSRF-TOKEN", csrfHeader)).andExpect(status().isOk());
            }
            mvc.perform(get(path).param("type", type).cookie(admin)).andExpect(jsonPath("$.data.items[0].reviewedAt").exists());
        }
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM admin_moderation_actions", Integer.class));
    }

    private ResultActions editReview(Cookie access, String type, int id, String body) throws Exception {
        return mvc.perform(patch("/api/admin/review/" + id + "/content").param("type", type).cookie(access, csrfCookie)
                .header("X-XSRF-TOKEN", csrfHeader).contentType("application/json").content(body));
    }

    @Test
    void adminEditsNoticeTranslation() throws Exception {
        Cookie admin = moderationAdmin();
        editReview(admin, "NOTICE", 1, """
                {"titleVi":"Thông báo","summaryKo":"고친 요약","summaryVi":" Tóm tắt ","contentVi":"- Ngày: 1/2"}
                """).andExpect(status().isOk());
        mvc.perform(get("/api/admin/review").param("type", "NOTICE").param("id", "1").cookie(admin))
                .andExpect(jsonPath("$.data.items[0].titleVi").value("Thông báo"))
                .andExpect(jsonPath("$.data.items[0].summaryKo").value("고친 요약"))
                .andExpect(jsonPath("$.data.items[0].summaryVi").value("Tóm tắt"))
                .andExpect(jsonPath("$.data.items[0].contentVi").value("- Ngày: 1/2"))
                .andExpect(jsonPath("$.data.items[0].reviewedAt").exists());
        // 검수가 끝난 뒤에도 다시 고칠 수 있고, 있던 내용은 비울 수 없다.
        editReview(admin, "NOTICE", 1, """
                {"titleVi":"Sửa lại","summaryKo":"고친 요약","summaryVi":"Tóm tắt","contentVi":"- Ngày: 1/3"}
                """).andExpect(status().isOk());
        editReview(admin, "NOTICE", 1, "{\"titleVi\":\"A\",\"summaryKo\":\" \"}").andExpect(status().isBadRequest());
        assertEquals("- Ngày: 1/3", db.queryForObject("SELECT content_vi FROM notice_ai_results", String.class));
        assertEquals(1, db.queryForObject("SELECT reviewed_by FROM notice_ai_results", Integer.class));
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM admin_moderation_actions WHERE action_type='EDIT'", Integer.class));
        editReview(admin, "NOTICE", 99, "{}").andExpect(status().isNotFound());
        editReview(admin, "POST", 1, "{}").andExpect(status().isBadRequest());
    }

    @Test
    void adminEditsEveryMenuWithSameName() throws Exception {
        Cookie admin = moderationAdmin();
        db.update("INSERT INTO meal_items (meal_item_id,menu_name_ko,menu_name_vi) VALUES (2,'밥','Cơm'),(3,'국','Canh')");
        editReview(admin, "MEAL_ITEM", 1, "{\"titleVi\":\"" + "a".repeat(151) + "\"}").andExpect(status().isBadRequest());
        editReview(admin, "MEAL_ITEM", 1, "{\"titleVi\":\"Cơm trắng\",\"contentVi\":\"Gạo\"}").andExpect(status().isOk());
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM meal_items WHERE menu_name_vi='Cơm trắng' AND ingredient_description_vi='Gạo'", Integer.class));
        assertEquals("Canh", db.queryForObject("SELECT menu_name_vi FROM meal_items WHERE meal_item_id=3", String.class));
        mvc.perform(get("/api/admin/review").param("type", "MEAL_ITEM").param("id", "1").cookie(admin))
                .andExpect(jsonPath("$.data.items[0].reviewedAt").exists());
    }

    @Test
    void onlyAdminCanEditTranslation() throws Exception {
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        editReview(access, "NOTICE", 1, "{}").andExpect(status().isForbidden());
    }

    private Cookie moderationAdmin() throws Exception {
        signup(send("SIGNUP")).andExpect(status().isOk());
        db.update("UPDATE members SET role='ADMIN'");
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
                new ClassPathResource("db/admin/moderation.sql"),
                new ClassPathResource("moderation-fixture.sql")).execute(db.getDataSource());
        return api("login", LOGIN).andReturn().getResponse().getCookie("accessToken");
    }

    private ResultActions resolveReport(Cookie admin, int id, boolean hide) throws Exception {
        return mvc.perform(patch("/api/admin/reports/" + id).cookie(admin, csrfCookie)
                .header("X-XSRF-TOKEN", csrfHeader).contentType("application/json")
                .content("{\"hide\":" + hide + "}"));
    }

    @Test
    void moderationPermissions() throws Exception {
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        for (String path : java.util.List.of("/admin/posts", "/admin/reports", "/api/admin/posts", "/api/admin/reports/1")) {
            mvc.perform(get(path).cookie(access)).andExpect(status().isForbidden());
        }
        resolveReport(access, 1, true).andExpect(status().isForbidden());
    }

    @Test
    void moderationSearchAndDelete() throws Exception {
        var admin = moderationAdmin();
        for (String path : java.util.List.of("/admin/posts", "/admin/reports", "/api/admin/posts/schools")) {
            mvc.perform(get(path).cookie(admin)).andExpect(status().isOk());
        }
        String path = "/api/admin/posts";
        mvc.perform(get(path).cookie(admin).param("keyword","광고").param("schoolId","2"))
                .andExpect(jsonPath("$.data.items.length()").value(1)).andExpect(jsonPath("$.data.items[0].id").value(2));
        mvc.perform(get(path).cookie(admin).param("type","COMMENT")).andExpect(jsonPath("$.data.items.length()").value(2));
        mvc.perform(delete(path + "/1?type=MESSAGE").cookie(admin, csrfCookie).header("X-XSRF-TOKEN", csrfHeader))
                .andExpect(status().isBadRequest());
        mvc.perform(delete(path + "/2?type=POST").cookie(admin)).andExpect(status().isForbidden());
        mvc.perform(delete(path + "/2?type=POST").cookie(admin, csrfCookie).header("X-XSRF-TOKEN", csrfHeader))
                .andExpect(status().isOk());
        assertTrue(db.queryForObject("SELECT is_deleted FROM posts WHERE post_id=2", Boolean.class));
        mvc.perform(get("/api/admin/reports/2").cookie(admin)).andExpect(jsonPath("$.data.canHide").value(false));
        resolveReport(admin, 2, true).andExpect(status().isNotFound());
        resolveReport(admin, 2, false).andExpect(status().isOk());
    }

    @Test
    void moderationReportsAndHistory() throws Exception {
        var admin = moderationAdmin();
        String path = "/api/admin/reports";
        mvc.perform(get(path).cookie(admin).param("type","COMMENT").param("status","PENDING"))
                .andExpect(jsonPath("$.data.items.length()").value(1));
        mvc.perform(get(path + "/1").cookie(admin)).andExpect(jsonPath("$.data.original.body").value("댓글 본문"));
        resolveReport(admin, 1, true).andExpect(status().isOk());
        resolveReport(admin, 1, true).andExpect(status().isConflict());
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM comments WHERE is_deleted", Integer.class));
        mvc.perform(get(path + "/3").cookie(admin)).andExpect(jsonPath("$.data.original.body").value("쪽지 원문"));
        resolveReport(admin, 3, true).andExpect(status().isOk());
        assertTrue(db.queryForObject("SELECT sender_deleted AND receiver_deleted FROM messages", Boolean.class));
        for (int id : java.util.List.of(4, 5)) {
            mvc.perform(get(path + "/" + id).cookie(admin)).andExpect(jsonPath("$.data.review").value(true))
                    .andExpect(jsonPath("$.data.original.body").exists());
            resolveReport(admin, id, true).andExpect(status().isBadRequest());
        }
        resolveReport(admin, 6, false).andExpect(status().isOk());
        assertEquals(3, db.queryForObject("SELECT COUNT(*) FROM reports WHERE status='RESOLVED' AND processed_by=1 AND processed_at IS NOT NULL", Integer.class));
        assertEquals(3, db.queryForObject("SELECT COUNT(*) FROM admin_moderation_actions WHERE admin_id=1", Integer.class));
    }

    @Test
    void failedAuditRollsBackHideAndResolution() throws Exception {
        var admin = moderationAdmin();
        db.execute("ALTER TABLE admin_moderation_actions ADD CONSTRAINT simulate_failure CHECK (admin_id <> 1)");
        resolveReport(admin, 2, true).andExpect(status().isInternalServerError());
        assertFalse(db.queryForObject("SELECT is_deleted FROM posts WHERE post_id=2", Boolean.class));
        assertEquals("PENDING", db.queryForObject("SELECT status FROM reports WHERE report_id=2", String.class));
    }

    private static final String ME = "/api/members/me";

    private ResultActions withdraw(Cookie access, String password, boolean confirmed) throws Exception {
        return mvc.perform(post(ME + "/withdraw").cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                .contentType("application/json").content("""
                    {"password":"%s","confirmed":%s}
                    """.formatted(password, confirmed)));
    }

    @Test
    void profileBelongsToSignedInMember() throws Exception {
        mvc.perform(get(ME)).andExpect(status().isUnauthorized());
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        db.update("INSERT INTO members(email,nickname,password_hash,status) VALUES ('other@test.dev','other','!','ACTIVE')");
        mvc.perform(get(ME).cookie(access)).andExpect(jsonPath("$.data.account.email").value("tester@gmail.com"))
                .andExpect(jsonPath("$.data.account.passwordHash").doesNotExist());
        mvc.perform(patch(ME).cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                .contentType("application/json").content("{\"nickname\":\" other \",\"notifications\":true}"))
                .andExpect(status().isConflict());
        mvc.perform(patch(ME).cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                .contentType("application/json").content("{\"nickname\":\"newName\",\"notifications\":true,\"memberId\":2}"))
                .andExpect(status().isOk());
        mvc.perform(get(ME).cookie(access)).andExpect(jsonPath("$.data.account.nickname").value("newName"))
                .andExpect(jsonPath("$.data.account.notifications").value(true));
        assertEquals("other", db.queryForObject("SELECT nickname FROM members WHERE member_id=2", String.class));
    }

    @Test
    @Sql({"/member-schema.sql", "/db/admin/member-suspensions.sql", "/child-fixture.sql"})
    void withdrawalRequiresConfirmationAndInvalidatesEverySession() throws Exception {
        db.execute("CREATE TABLE calendar_integrations(member_id BIGINT PRIMARY KEY)");
        db.execute("CREATE TABLE calendar_events(member_id BIGINT REFERENCES calendar_integrations(member_id))");
        db.update("INSERT INTO calendar_integrations VALUES (1)");
        db.update("INSERT INTO calendar_events VALUES (1)");
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        var second = api("login", LOGIN).andReturn().getResponse();
        db.update("INSERT INTO subscriptions VALUES (1,1,'ACTIVE',DATEADD('DAY', 2, CURRENT_TIMESTAMP))");
        saveChild(access, null, 1, 2).andExpect(status().isOk());
        mvc.perform(get(ME).cookie(access)).andExpect(jsonPath("$.data.plan.premium").value(true))
                .andExpect(jsonPath("$.data.schools[0].representative").value(true));
        mvc.perform(post(ME + "/withdraw").cookie(access)).andExpect(status().isForbidden());
        withdraw(access, "password1", false).andExpect(status().isBadRequest());
        withdraw(access, "wrong", true).andExpect(status().isBadRequest());
        assertEquals("ACTIVE", db.queryForObject("SELECT status FROM subscriptions", String.class));
        withdraw(access, "password1", true).andExpect(status().isOk())
                .andExpect(cookie().maxAge("accessToken", 0)).andExpect(cookie().maxAge("refreshToken", 0));
        assertEquals("CANCELED", db.queryForObject("SELECT status FROM subscriptions", String.class));
        assertEquals("WITHDRAWN", db.queryForObject("SELECT status FROM members", String.class));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM calendar_integrations", Integer.class));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM calendar_events", Integer.class));
        assertNotEquals("tester@gmail.com", db.queryForObject("SELECT email FROM members", String.class));
        for (String table : java.util.List.of("children","school_follows","refresh_tokens","member_consents","email_verifications")) {
            assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class));
        }
        mvc.perform(get(ME).cookie(second.getCookie("accessToken"))).andExpect(status().isUnauthorized());
        api("refresh", "{}", second.getCookie("refreshToken")).andExpect(status().isUnauthorized());
        api("login", LOGIN).andExpect(status().isUnauthorized());
    }

    @Test
    void withdrawalCancelsRecurringBilling() throws Exception {
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        db.execute("CREATE TABLE subscriptions(member_id BIGINT, plan_type VARCHAR, status VARCHAR, next_billing_at TIMESTAMP, cancelled_at TIMESTAMP)");
        db.execute("CREATE TABLE billing_keys(billing_key_id BIGINT, member_id BIGINT, billing_key VARCHAR, is_active BOOLEAN, card_company VARCHAR, card_number_masked VARCHAR)");
        try {
            db.update("INSERT INTO subscriptions VALUES (1,'PAID','ACTIVE',CURRENT_TIMESTAMP,NULL)");
            db.update("INSERT INTO billing_keys VALUES (1,1,'test',TRUE,'card','1234')");
            mvc.perform(get(ME).cookie(access)).andExpect(jsonPath("$.data.plan.nextBillingAt").exists());
            withdraw(access,"password1",true).andExpect(status().isOk());
            assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM subscriptions WHERE status='CANCELLED' AND cancelled_at IS NOT NULL AND next_billing_at IS NULL", Integer.class));
            assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM billing_keys WHERE is_active OR billing_key='test'", Integer.class));
        } finally {
            db.execute("DROP TABLE billing_keys");
        }
    }

    private static final String ALLERGIES = CHILDREN + "/1/allergies";

    private ResultActions allergies(Cookie access, boolean agreed, String numbers) throws Exception {
        return mvc.perform(patch(ALLERGIES).cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader)
                .contentType("application/json").content("{\"agreed\":" + agreed + ",\"numbers\":" + numbers + "}"));
    }

    @Test
    @Sql({"/member-schema.sql", "/db/admin/member-suspensions.sql", "/child-fixture.sql", "/allergy-fixture.sql"})
    void allergyConsentAndOwnership() throws Exception {
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        saveChild(access, null, 1, 1).andExpect(status().isOk());
        mvc.perform(get(ME + "/allergy-items").cookie(access)).andExpect(jsonPath("$.data.length()").value(19));
        mvc.perform(get(ALLERGIES).cookie(access)).andExpect(jsonPath("$.data.agreed").value(false));
        allergies(access, false, "[1]").andExpect(status().isBadRequest());
        for (String invalid : List.of("[]", "[1,1]", "[0]", "[20]", "[null]")) {
            allergies(access, true, invalid).andExpect(status().isBadRequest());
        }
        assertNull(db.queryForObject("SELECT allergy_codes_enc FROM children", String.class));
        db.update("UPDATE children SET member_id=999");
        mvc.perform(get(ALLERGIES).cookie(access)).andExpect(status().isNotFound());
        allergies(access, true, "[1]").andExpect(status().isNotFound());
        mvc.perform(delete(ALLERGIES).cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader))
                .andExpect(status().isNotFound());
    }

    @Test
    @Sql({"/member-schema.sql", "/db/admin/member-suspensions.sql", "/child-fixture.sql", "/allergy-fixture.sql"})
    void encryptedAllergiesReachMealsAndAlarms(@Autowired SqlSessionFactory sessions,
                                               @Autowired MealAllergyCodeParser parser,
                                               @Autowired WebApplicationContext context) throws Exception {
        var access = signup(send("SIGNUP")).andReturn().getResponse().getCookie("accessToken");
        db.update("INSERT INTO subscriptions VALUES (1,1,'ACTIVE',DATEADD('DAY', 1, CURRENT_TIMESTAMP))");
        saveChild(access, null, 1, 1).andExpect(status().isOk());
        saveChild(access, null, 1, 3).andExpect(status().isOk());
        allergies(access, true, "[1,5,19]").andExpect(status().isOk());
        String encrypted = db.queryForObject("SELECT allergy_codes_enc FROM children WHERE child_id=1", String.class);
        assertTrue(encrypted.startsWith("v1:"));
        assertFalse(encrypted.contains("1,5,19"));
        assertThrows(backend.spring.melinkbackend.common.exception.BusinessException.class, () -> parser.parse(999L, encrypted));
        mvc.perform(get(CHILDREN + "/2/allergies").cookie(access)).andExpect(jsonPath("$.data.numbers").isEmpty());
        allergies(access, true, "[5,6]").andExpect(status().isOk());
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM member_consents WHERE consent_type='ALLERGY:1' AND is_agreed AND agreed_at IS NOT NULL", Integer.class));
        mvc.perform(get(ALLERGIES).cookie(access)).andExpect(jsonPath("$.data.numbers[0]").value(5));
        try (var session = sessions.openSession()) {
            var meals = session.getMapper(MealQueryMapper.class);
            var codes = meals.findChildAllergyCodes(1L, 1L);
            assertEquals(List.of(5, 6), parser.parse(1L, codes.getFirst()));
            var children = session.getMapper(AlarmScheduleMapper.class).findChildAllergies();
            assertEquals(1, children.size());
            var alarms = mock(AlarmScheduleMapper.class);
            var sender = mock(AlarmService.class);
            var menu = new AlarmMealMenu();
            menu.setAllergyNumber(5);
            menu.setMealId(77L);
            var today = LocalDate.now();
            when(alarms.findChildAllergies()).thenReturn(children);
            when(alarms.findMealMenus(1L, today.plusDays(1))).thenReturn(List.of(menu));
            var scheduler = new AlarmScheduleService(sender, alarms, parser, context);
            assertEquals(1, scheduler.sendAllergyMealAlarms(today));
            menu.setAllergyNumber(7);
            assertEquals(0, scheduler.sendAllergyMealAlarms(today));
        }
        mvc.perform(delete(ALLERGIES).cookie(access, csrfCookie).header("X-XSRF-TOKEN", csrfHeader))
                .andExpect(status().isOk());
        assertNull(db.queryForObject("SELECT allergy_codes_enc FROM children WHERE child_id=1", String.class));
        mvc.perform(get(ALLERGIES).cookie(access)).andExpect(jsonPath("$.data.agreed").value(false));
        allergies(access, true, "[19]").andExpect(status().isOk());
    }

    @Test
    void adminMemberManagement() throws Exception {
        var member = signup(send("SIGNUP")).andExpect(status().isOk()).andReturn().getResponse();
        Cookie access = member.getCookie("accessToken");
        String users = "/api/admin/users";
        mvc.perform(get(users).cookie(access)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").cookie(access)).andExpect(status().isForbidden());
        db.update("""
                INSERT INTO members (email, nickname, password_hash, language, role, status, email_verified)
                SELECT 'admin@gmail.com', 'manager', password_hash, 'ko', 'ADMIN', 'ACTIVE', TRUE FROM members
                """);
        Cookie admin = api("login", LOGIN.replace("tester@", "admin@")).andExpect(status().isOk())
                .andReturn().getResponse().getCookie("accessToken");
        mvc.perform(get("/admin/users").cookie(admin, csrfCookie)).andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("XSRF-TOKEN"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-admin-id=\"2\"")));
        mvc.perform(get(users).cookie(admin).param("keyword", "ESTER@"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.members[0].passwordHash").doesNotExist());
        mvc.perform(get(users).cookie(admin).param("keyword", "anag"))
                .andExpect(jsonPath("$.data.members[0].nickname").value("manager"));
        mvc.perform(get(users).cookie(admin).param("page", "1"))
                .andExpect(jsonPath("$.data.members").isEmpty());
        mvc.perform(get(users + "/1").cookie(admin)).andExpect(status().isOk());
        mvc.perform(get(users + "/999").cookie(admin)).andExpect(status().isNotFound());
        db.execute("CREATE TABLE schools (school_id BIGINT, school_name VARCHAR(50))");
        db.execute("CREATE TABLE children (member_id BIGINT, school_id BIGINT)");
        db.execute("CREATE TABLE school_follows (member_id BIGINT, school_id BIGINT, is_representative BOOLEAN)");
        db.execute("CREATE TABLE subscriptions (subscription_id BIGINT, member_id BIGINT, status VARCHAR(30))");
        db.update("INSERT INTO schools VALUES (1, 'school')");
        db.update("INSERT INTO children VALUES (1, 1)");
        db.update("INSERT INTO school_follows VALUES (1, 1, TRUE)");
        db.update("INSERT INTO subscriptions VALUES (1, 1, 'ACTIVE')");
        mvc.perform(get(users + "/1").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.followedSchools[0]").value("school"))
                .andExpect(jsonPath("$.data.childSchools[0]").value("school"))
                .andExpect(jsonPath("$.data.member.subscriptionStatus").value("ACTIVE"));
        changeStatus(admin, 2, true, "test").andExpect(status().isForbidden());
        changeStatus(access, 2, true, "test").andExpect(status().isForbidden());
        changeStatus(admin, 1, true, " ").andExpect(status().isBadRequest());
        changeStatus(admin, 1, true, "policy").andExpect(status().isOk());
        changeStatus(admin, 1, true, "second").andExpect(status().isBadRequest());
        mvc.perform(get(users).cookie(admin).param("suspended", "true"))
                .andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(get(users + "/1").cookie(admin)).andExpect(jsonPath("$.data.suspensionReason").value("policy"));
        api("login", LOGIN).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("policy")));
        mvc.perform(get("/mypage").cookie(access)).andExpect(status().isUnauthorized());
        changeStatus(admin, 1, false, "").andExpect(status().isOk());
        api("refresh", "{}", member.getCookie("refreshToken")).andExpect(status().isUnauthorized());
        api("login", LOGIN).andExpect(status().isOk());
        assertEquals(2L, db.queryForObject("SELECT released_by FROM member_suspensions", Long.class));
    }

    private ResultActions changeStatus(Cookie account, int id, boolean suspended, String reason) throws Exception {
        return mvc.perform(patch("/api/admin/users/" + id + "/status")
                .cookie(csrfCookie, account).header("X-XSRF-TOKEN", csrfHeader).contentType("application/json")
                .content("""
                        {"suspended":%s,"reason":"%s"}
                        """.formatted(suspended, reason)));
    }

    @Test
    void adminAccessWithJwt(@Autowired SchoolService schools) throws Exception {
        String path = "/api/admin/schools/sync";
        mvc.perform(post(path).cookie(csrfCookie).header("X-XSRF-TOKEN", csrfHeader))
                .andExpect(status().isUnauthorized());

        var member = signup(send("SIGNUP")).andExpect(status().isOk()).andReturn().getResponse();
        mvc.perform(post(path).cookie(csrfCookie, member.getCookie("accessToken"))
                        .header("X-XSRF-TOKEN", csrfHeader))
                .andExpect(status().isForbidden());
        verify(schools, never()).syncSchools();

        db.update("UPDATE members SET role = 'ADMIN' WHERE email = ?", "tester@gmail.com");
        var admin = api("login", LOGIN).andExpect(status().isOk()).andReturn().getResponse();
        mvc.perform(post(path).cookie(csrfCookie, admin.getCookie("accessToken"))
                        .header("X-XSRF-TOKEN", csrfHeader))
                .andExpect(status().isOk());
        verify(schools).syncSchools();
    }

    @Test
    void resendAndGuessLimit() throws Exception {
        String first = send("SIGNUP");
        api("code", """
                {"email":"tester@gmail.com","purpose":"SIGNUP"}
                """).andExpect(status().isBadRequest());
        db.update("UPDATE email_verifications SET created_at = TIMESTAMP '2000-01-01 00:00:00'");
        String current = send("SIGNUP");
        String wrong = current.equals(first) ? (current.equals("000000") ? "111111" : "000000") : first;
        for (int i = 0; i < 5; i++) {
            signup(wrong).andExpect(status().isBadRequest());
        }
        signup(current).andExpect(status().isBadRequest());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM members", Integer.class));
    }

    @Test
    void suspendedAccountCannotLoginOrRefresh() throws Exception {
        var response = signup(send("SIGNUP")).andExpect(status().isOk()).andReturn().getResponse();
        db.update("UPDATE members SET status='SUSPENDED'");
        api("login", LOGIN).andExpect(status().isForbidden());
        api("refresh", "{}", response.getCookie("refreshToken")).andExpect(status().isUnauthorized());
    }
}
