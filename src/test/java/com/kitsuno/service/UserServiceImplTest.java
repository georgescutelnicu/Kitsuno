package com.kitsuno.service;

import com.kitsuno.dao.UserDAO;
import com.kitsuno.dto.UserDTO;
import com.kitsuno.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BindingResult;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final String ENCODED_PASSWORD = "$2a$10$" + "a".repeat(53);
    private static final String API_KEY_PATTERN = "[0-9a-f]{32}";
    private static final String TOKEN_PATTERN = "[0-9a-f]{64}";

    @Mock
    private UserDAO userDAO;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private EmailService emailService;

    @Mock
    private BindingResult bindingResult;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
        user = new User("user1", "user1@example.com", ENCODED_PASSWORD, true);
        user.setId(1);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testFindById() {
        when(userDAO.findById(1)).thenReturn(Optional.of(user));

        assertThat(userService.findById(1)).containsSame(user);
    }

    @Test
    void testFindByUsername() {
        when(userDAO.findByUsername("user1")).thenReturn(Optional.of(user));

        assertThat(userService.findByUsername("user1")).containsSame(user);
    }

    @Test
    void testFindByUsernameNonExisting() {
        when(userDAO.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThat(userService.findByUsername("nobody")).isEmpty();
    }

    @Test
    void testFindByEmail() {
        when(userDAO.findByEmail("user1@example.com")).thenReturn(Optional.of(user));

        assertThat(userService.findByEmail("user1@example.com")).containsSame(user);
    }

    @Test
    void testFindByApiKey() {
        when(userDAO.findByApiKey("apikey1")).thenReturn(Optional.of(user));

        assertThat(userService.findByApiKey("apikey1")).containsSame(user);
    }

    @Test
    void testFindByVerificationToken() {
        when(userDAO.findByVerificationToken("token")).thenReturn(Optional.of(user));

        assertThat(userService.findByVerificationToken("token")).containsSame(user);
    }

    @Test
    void testSave() {
        when(userDAO.save(user)).thenReturn(user);

        assertThat(userService.save(user)).isSameAs(user);
    }

    @Test
    void testRegisterUser() {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("user1");
        userDTO.setEmail("user1@example.com");
        userDTO.setPassword("Password.1");
        userDTO.setConfirmPassword("Password.1");
        when(passwordEncoder.encode("Password.1")).thenReturn(ENCODED_PASSWORD);

        boolean result = userService.registerUser(userDTO, bindingResult);

        assertThat(result).isTrue();

        InOrder inOrder = inOrder(userDAO, emailService);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        inOrder.verify(userDAO).save(captor.capture());
        User saved = captor.getValue();
        inOrder.verify(emailService).sendVerificationEmail("user1@example.com", saved.getVerificationToken());

        assertThat(saved.getUsername()).isEqualTo("user1");
        assertThat(saved.getEmail()).isEqualTo("user1@example.com");
        assertThat(saved.getPassword()).isEqualTo(ENCODED_PASSWORD).isNotEqualTo("Password.1");
        assertThat(saved.getApiKey()).matches(API_KEY_PATTERN);
        assertThat(saved.getVerificationToken()).matches(TOKEN_PATTERN);
        assertThat(saved.isEnabled()).isFalse();
        verifyNoInteractions(bindingResult);
    }

    @Test
    void testRegisterUserGivesEachUserADifferentApiKeyAndToken() {
        UserDTO first = new UserDTO();
        first.setUsername("user1");
        first.setEmail("user1@example.com");
        first.setPassword("Password.1");
        UserDTO second = new UserDTO();
        second.setUsername("user2");
        second.setEmail("user2@example.com");
        second.setPassword("Password.1");
        when(passwordEncoder.encode("Password.1")).thenReturn(ENCODED_PASSWORD);

        userService.registerUser(first, bindingResult);
        userService.registerUser(second, bindingResult);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDAO, times(2)).save(captor.capture());
        User savedFirst = captor.getAllValues().get(0);
        User savedSecond = captor.getAllValues().get(1);

        assertThat(savedFirst.getApiKey()).isNotEqualTo(savedSecond.getApiKey());
        assertThat(savedFirst.getVerificationToken()).isNotEqualTo(savedSecond.getVerificationToken());
    }

    @Test
    void testVerifyUserEnablesTheUserAndClearsTheToken() {
        user.setEnabled(false);
        user.setVerificationToken("token");
        when(userDAO.findByVerificationToken("token")).thenReturn(Optional.of(user));

        boolean result = userService.verifyUser("token");

        assertThat(result).isTrue();
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getVerificationToken()).isNull();
        verify(userDAO).save(user);
    }

    @Test
    void testVerifyUserUnknownToken() {
        when(userDAO.findByVerificationToken("bad-token")).thenReturn(Optional.empty());

        boolean result = userService.verifyUser("bad-token");

        assertThat(result).isFalse();
        verify(userDAO, never()).save(any());
    }

    @Test
    void testUpdateVerificationTokenForUnverifiedUser() {
        user.setEnabled(false);
        user.setVerificationToken("old-token");
        when(userDAO.findByEmail("user1@example.com")).thenReturn(Optional.of(user));

        userService.updateVerificationToken("user1@example.com");

        assertThat(user.getVerificationToken()).isNotEqualTo("old-token").matches(TOKEN_PATTERN);

        InOrder inOrder = inOrder(userDAO, emailService);
        inOrder.verify(userDAO).save(user);
        inOrder.verify(emailService).sendVerificationEmail("user1@example.com", user.getVerificationToken());
    }

    @Test
    void testUpdateVerificationTokenForAlreadyVerifiedUserDoesNothing() {
        user.setEnabled(true);
        user.setVerificationToken(null);
        when(userDAO.findByEmail("user1@example.com")).thenReturn(Optional.of(user));

        userService.updateVerificationToken("user1@example.com");

        assertThat(user.getVerificationToken()).isNull();
        verify(userDAO, never()).save(any());
        verifyNoInteractions(emailService);
    }

    @Test
    void testUpdateVerificationTokenForUnknownEmailDoesNothing() {
        when(userDAO.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        userService.updateVerificationToken("nobody@example.com");

        verify(userDAO, never()).save(any());
        verifyNoInteractions(emailService);
    }

    @Test
    void testUpdateUsernameAndRefreshAuthentication() {
        UserDetails updatedDetails = org.springframework.security.core.userdetails.User
                .withUsername("newuser1")
                .password(ENCODED_PASSWORD)
                .authorities("ROLE_USER")
                .build();
        when(userDetailsService.loadUserByUsername("newuser1")).thenReturn(updatedDetails);

        userService.updateUsernameAndRefreshAuthentication(user, "newuser1");

        assertThat(user.getUsername()).isEqualTo("newuser1");

        InOrder inOrder = inOrder(userDAO, userDetailsService);
        inOrder.verify(userDAO).save(user);
        inOrder.verify(userDetailsService).loadUserByUsername("newuser1");

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal()).isSameAs(updatedDetails);
        assertThat(authentication.getCredentials()).isEqualTo(ENCODED_PASSWORD);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }

    @Test
    void testUpdateUsernameAndRefreshAuthenticationWhenUserDetailsCannotBeLoaded() {
        when(userDetailsService.loadUserByUsername("newuser1"))
                .thenThrow(new UsernameNotFoundException("User newuser1 not found!"));

        assertThatThrownBy(() -> userService.updateUsernameAndRefreshAuthentication(user, "newuser1"))
                .isInstanceOf(UsernameNotFoundException.class);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void testUpdatePassword() {
        String newEncodedPassword = "$2a$10$" + "b".repeat(53);
        when(passwordEncoder.encode("NewPassword.2")).thenReturn(newEncodedPassword);

        userService.updatePassword(user, "NewPassword.2");

        assertThat(user.getPassword()).isEqualTo(newEncodedPassword);
        verify(userDAO).save(user);
    }

    @Test
    void testGenerateApiKey() {
        String first = userService.generateApiKey();
        String second = userService.generateApiKey();

        assertThat(first).matches(API_KEY_PATTERN);
        assertThat(second).matches(API_KEY_PATTERN);
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void testUpdateApiKey() {
        user.setApiKey("old-api-key");

        userService.updateApiKey(user);

        assertThat(user.getApiKey()).isNotEqualTo("old-api-key").matches(API_KEY_PATTERN);
        verifyNoInteractions(userDAO);
    }
}