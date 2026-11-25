package com.kitsuno.utils;

import com.kitsuno.entity.User;
import com.kitsuno.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityUtilsTest {

    @Mock
    private UserService userService;

    private UserDetails userDetails;

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
        userDetails = org.springframework.security.core.userdetails.User
                .withUsername("user1")
                .password("password")
                .authorities("ROLE_USER")
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testGetAuthenticatedUserWhenLoggedIn() {
        User user = new User("user1", "user1@example.com", "x".repeat(60), true);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                userDetails, userDetails.getPassword(), userDetails.getAuthorities()));
        when(userService.findByUsername("user1")).thenReturn(Optional.of(user));

        Optional<User> result = SecurityUtils.getAuthenticatedUser(userService);

        assertThat(result).containsSame(user);
    }

    @Test
    void testGetAuthenticatedUserWhenTheUserNoLongerExists() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                userDetails, userDetails.getPassword(), userDetails.getAuthorities()));
        when(userService.findByUsername("user1")).thenReturn(Optional.empty());

        assertThat(SecurityUtils.getAuthenticatedUser(userService)).isEmpty();
        verify(userService).findByUsername("user1");
    }

    @Test
    void testGetAuthenticatedUserWithNoAuthentication() {
        assertThat(SecurityUtils.getAuthenticatedUser(userService)).isEmpty();

        verifyNoInteractions(userService);
    }

    @Test
    void testGetAuthenticatedUserForAnonymousVisitor() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThat(SecurityUtils.getAuthenticatedUser(userService)).isEmpty();
        verifyNoInteractions(userService);
    }

    @Test
    void testGetAuthenticatedUserWhenThePrincipalIsNotUserDetails() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "user1", "password", AuthorityUtils.createAuthorityList("ROLE_USER")));

        assertThat(SecurityUtils.getAuthenticatedUser(userService)).isEmpty();
        verifyNoInteractions(userService);
    }

    @Test
    void testGetAuthenticatedUserWhenTheTokenIsNotAuthenticated() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetails, userDetails.getPassword()));

        assertThat(SecurityUtils.getAuthenticatedUser(userService)).isEmpty();
        verifyNoInteractions(userService);
    }
}