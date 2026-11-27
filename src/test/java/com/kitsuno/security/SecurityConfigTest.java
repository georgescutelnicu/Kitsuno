package com.kitsuno.security;

import com.kitsuno.entity.User;
import com.kitsuno.service.UserDetailsServiceImpl;
import com.kitsuno.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Optional;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityConfigTest.ProbeController.class)
@Import({
        SecurityConfig.class,
        AuthenticationService.class,
        SecurityConfigTest.ProbeController.class,
        SecurityConfigTest.TestSecurityBeansConfig.class
})
class SecurityConfigTest {

    private static final String RAW_PASSWORD = "Password.1";
    private static final String ENCODED_PASSWORD = new BCryptPasswordEncoder().encode(RAW_PASSWORD);

    @TestConfiguration
    static class TestSecurityBeansConfig {

        @Bean
        DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
            DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
            provider.setUserDetailsService(userDetailsService);
            provider.setPasswordEncoder(passwordEncoder);
            return provider;
        }
    }

    @RestController
    public static class ProbeController {

        @RequestMapping("/**")
        public String probe(Principal principal) {
            return principal == null ? "anonymous" : principal.getName();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @BeforeEach
    void setup() {
        new AuthenticationService(userService);
    }

    private UserDetails userDetails(boolean enabled) {
        return org.springframework.security.core.userdetails.User
                .withUsername("user1")
                .password(ENCODED_PASSWORD)
                .authorities("ROLE_USER")
                .disabled(!enabled)
                .build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/logout", "/updateUsername", "/updatePassword", "/updateApiKey", "/profile",
            "/flashcards", "/flashcards/export_flashcards_csv", "/flashcards/export_flashcards_anki"})
    void testProtectedPagesRedirectAnonymousVisitorsToTheLoginPage(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/logout", "/updateUsername", "/updatePassword", "/updateApiKey", "/profile",
            "/flashcards", "/flashcards/export_flashcards_csv", "/flashcards/export_flashcards_anki"})
    @WithMockUser(username = "user1")
    void testProtectedPagesAreOpenToLoggedInUsers(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().string("user1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/login", "/register", "/verify", "/resend-verification", "/vocabulary",
            "/hiragana", "/katakana", "/practice-hiragana", "/practice-katakana", "/kanji", "/kanji/日",
            "/grammar", "/grammar/1", "/about", "/privacypolicy"})
    void testPublicPagesAreOpenToAnonymousVisitors(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().string("anonymous"));
    }

    @Test
    @WithMockUser(username = "user1")
    void testFormPostWithoutACsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/updateUsername"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user1")
    void testFormPostWithACsrfTokenIsAccepted() throws Exception {
        mockMvc.perform(post("/updateUsername").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void testApiRequestWithoutAKeyIsRejected() throws Exception {
        mockMvc.perform(get("/api/probe"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(startsWith("API Key is missing")));
    }

    @Test
    void testApiRequestWithAnUnknownKeyIsRejected() throws Exception {
        when(userService.findByApiKey("bad-key")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/probe").header("API-KEY", "bad-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(startsWith("Invalid API Key")));
    }

    @Test
    void testApiRequestWithAValidKeyIsAuthenticatedAsTheKey() throws Exception {
        when(userService.findByApiKey("good-key")).thenReturn(
                Optional.of(new User("user1", "user1@example.com", "x".repeat(60), true)));

        mockMvc.perform(get("/api/probe").header("API-KEY", "good-key"))
                .andExpect(status().isOk())
                .andExpect(content().string("good-key"));
    }

    @Test
    void testApiPostWithAValidKeyDoesNotNeedACsrfToken() throws Exception {
        when(userService.findByApiKey("good-key")).thenReturn(
                Optional.of(new User("user1", "user1@example.com", "x".repeat(60), true)));

        mockMvc.perform(post("/api/probe").header("API-KEY", "good-key"))
                .andExpect(status().isOk());
    }

    @Test
    void testApiPostWithoutAKeyIsUnauthorizedAndNotForbidden() throws Exception {
        mockMvc.perform(post("/api/probe"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testLoginWithTheRightPassword() throws Exception {
        when(userDetailsService.loadUserByUsername("user1")).thenReturn(userDetails(true));

        mockMvc.perform(formLogin("/login").user("user1").password(RAW_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/vocabulary"))
                .andExpect(authenticated().withUsername("user1"));
    }

    @Test
    void testLoginWithTheWrongPassword() throws Exception {
        when(userDetailsService.loadUserByUsername("user1")).thenReturn(userDetails(true));

        mockMvc.perform(formLogin("/login").user("user1").password("WrongPassword.1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void testLoginWithAnUnknownUser() throws Exception {
        when(userDetailsService.loadUserByUsername("nobody"))
                .thenThrow(new UsernameNotFoundException("User nobody not found!"));

        mockMvc.perform(formLogin("/login").user("nobody").password(RAW_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void testLoginWithAnAccountThatIsNotVerifiedYet() throws Exception {
        when(userDetailsService.loadUserByUsername("user1")).thenReturn(userDetails(false));

        mockMvc.perform(formLogin("/login").user("user1").password(RAW_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    @WithMockUser(username = "user1")
    void testLogout() throws Exception {
        mockMvc.perform(post("/logout").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }
}