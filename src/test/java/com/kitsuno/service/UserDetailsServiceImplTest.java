package com.kitsuno.service;

import com.kitsuno.dao.UserDAO;
import com.kitsuno.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

    private static final String ENCODED_PASSWORD = "$2a$10$" + "a".repeat(53);

    @Mock
    private UserDAO userDAO;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    @Test
    void testLoadUserByUsernameEnabledUser() {
        User user = new User("user1", "user1@example.com", ENCODED_PASSWORD, true);
        when(userDAO.findByUsername("user1")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("user1");

        assertThat(details.getUsername()).isEqualTo("user1");
        assertThat(details.getPassword()).isEqualTo(ENCODED_PASSWORD);
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.isAccountNonLocked()).isTrue();
        assertThat(details.isAccountNonExpired()).isTrue();
        assertThat(details.isCredentialsNonExpired()).isTrue();
        assertThat(details.getAuthorities()).isEmpty();
    }

    @Test
    void testLoadUserByUsernameDisabledUserIsDisabledAndLocked() {
        User user = new User("user1", "user1@example.com", ENCODED_PASSWORD, false);
        when(userDAO.findByUsername("user1")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("user1");

        assertThat(details.isEnabled()).isFalse();
        assertThat(details.isAccountNonLocked()).isFalse();
        assertThat(details.isAccountNonExpired()).isTrue();
        assertThat(details.isCredentialsNonExpired()).isTrue();
    }

    @Test
    void testLoadUserByUsernameNotFound() {
        when(userDAO.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("nobody"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("User nobody not found!");
    }
}