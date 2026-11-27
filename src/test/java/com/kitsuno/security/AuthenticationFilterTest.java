package com.kitsuno.security;

import com.kitsuno.entity.User;
import com.kitsuno.service.UserService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationFilterTest {

    @Mock
    private UserService userService;

    @Mock
    private FilterChain filterChain;

    private final AuthenticationFilter filter = new AuthenticationFilter();

    private MockHttpServletResponse response;

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
        new AuthenticationService(userService);
        response = new MockHttpServletResponse();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testRequestsOutsideTheApiAreNotChecked() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/profile");

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(userService);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void testApiRequestWithAValidKeyIsAuthenticated() throws Exception {
        User user = new User("user1", "user1@example.com", "x".repeat(60), true);
        when(userService.findByApiKey("good-key")).thenReturn(Optional.of(user));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/flashcards");
        request.addHeader("API-KEY", "good-key");

        filter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isInstanceOf(ApiKeyAuthentication.class);
        assertThat(authentication.getPrincipal()).isEqualTo("good-key");
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEmpty();
        verify(filterChain).doFilter(request, response);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api", "/api/flashcards", "/api/hiragana/a", "/api/kanji/1"})
    void testApiRequestWithoutAKeyIsRejected(String uri) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString()).isEqualTo("API Key is missing");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void testApiRequestWithAnUnknownKeyIsRejected() throws Exception {
        when(userService.findByApiKey("bad-key")).thenReturn(Optional.empty());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/flashcards");
        request.addHeader("API-KEY", "bad-key");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString()).isEqualTo("Invalid API Key");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}