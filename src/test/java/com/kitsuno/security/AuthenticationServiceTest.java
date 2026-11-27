package com.kitsuno.security;

import com.kitsuno.entity.User;
import com.kitsuno.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserService userService;

    private AuthenticationService authenticationService;

    @BeforeEach
    void setup() {
        authenticationService = new AuthenticationService(userService);
    }

    private MockHttpServletRequest requestWithKey(String headerName, String apiKey) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(headerName, apiKey);
        return request;
    }

    @Test
    void testGetAuthenticationWithAValidKey() {
        User user = new User("user1", "user1@example.com", "x".repeat(60), true);
        when(userService.findByApiKey("good-key")).thenReturn(Optional.of(user));

        Authentication authentication = AuthenticationService.getAuthentication(requestWithKey("API-KEY", "good-key"));

        assertThat(authentication).isInstanceOf(ApiKeyAuthentication.class);
        assertThat(authentication.getPrincipal()).isEqualTo("good-key");
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getAuthorities()).isEmpty();
    }

    @Test
    void testGetAuthenticationWithoutTheHeader() {
        assertThatThrownBy(() -> AuthenticationService.getAuthentication(new MockHttpServletRequest()))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("API Key is missing");

        verifyNoInteractions(userService);
    }

    @Test
    void testGetAuthenticationWithAnUnknownKey() {
        when(userService.findByApiKey("bad-key")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> AuthenticationService.getAuthentication(requestWithKey("API-KEY", "bad-key")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid API Key");
    }

    @Test
    void testGetAuthenticationWithAnEmptyKey() {
        assertThatThrownBy(() -> AuthenticationService.getAuthentication(requestWithKey("API-KEY", "")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid API Key");

        verify(userService).findByApiKey("");
    }
}