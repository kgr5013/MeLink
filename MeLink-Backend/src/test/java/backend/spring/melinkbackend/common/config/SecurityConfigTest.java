package backend.spring.melinkbackend.common.config;

import backend.spring.melinkbackend.member.security.AuthCookies;
import backend.spring.melinkbackend.member.service.TokenService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(SecurityConfigTest.TestConfig.class)
class SecurityConfigTest {

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, TestController.class})
    static class TestConfig {
    }

    @RestController
    static class TestController {
        @RequestMapping("/**")
        String endpoint() {
            return "ok";
        }
    }

    @MockitoBean
    private TokenService tokens;

    @MockitoBean
    private AuthCookies cookies;

    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void publicPagesAndSchoolSearch() throws Exception {
        for (String path : new String[]{"/", "/login", "/signup", "/schools", "/api/schools", "/css/site.css"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
        mvc.perform(post("/api/schools").with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void memberAccess() throws Exception {
        mvc.perform(get("/mypage")).andExpect(status().isUnauthorized());
        mvc.perform(get("/mypage").with(user("member"))).andExpect(status().isOk());
    }

    @Test
    void adminAccess() throws Exception {
        for (String path : new String[]{"/admin/users", "/api/admin/users"}) {
            mvc.perform(get(path).with(user("member"))).andExpect(status().isForbidden());
            mvc.perform(get(path).with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        }
    }

    @Test
    void csrfRequiredForWrites() throws Exception {
        mvc.perform(post("/api/posts").with(user("member"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/posts").with(user("member")).with(csrf())).andExpect(status().isOk());
    }

    @Test
    void passwordHash(@Autowired PasswordEncoder encoder) {
        String hash = encoder.encode("sample");
        assertNotEquals("sample", hash);
        assertTrue(encoder.matches("sample", hash));
        assertFalse(encoder.matches("wrong", hash));
    }
}
