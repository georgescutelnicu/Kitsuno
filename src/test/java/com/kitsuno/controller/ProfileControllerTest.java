package com.kitsuno.controller;

import com.kitsuno.dto.PasswordUpdateDTO;
import com.kitsuno.dto.UsernameUpdateDTO;
import com.kitsuno.entity.User;
import com.kitsuno.service.FlashcardService;
import com.kitsuno.service.UserService;
import com.kitsuno.utils.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProfileController.class)
public class ProfileControllerTest {

    private static final String OLD_PASSWORD = "OldPassword.1";
    private static final String NEW_PASSWORD = "NewPassword.2";
    private static final String ENCODED_OLD_PASSWORD = "encoded-old-password";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BCryptPasswordEncoder passwordEncoder;

    @MockBean
    private UserService userService;

    @MockBean
    private FlashcardService flashcardService;

    private MockedStatic<SecurityUtils> securityUtils;
    private User user;

    @BeforeEach
    public void setup() {
        securityUtils = Mockito.mockStatic(SecurityUtils.class);

        user = new User();
        user.setId(1);
        user.setUsername("user1");
        user.setPassword(ENCODED_OLD_PASSWORD);
        user.setApiKey("apikey1");

        securityUtils.when(() -> SecurityUtils.getAuthenticatedUser(userService))
                .thenReturn(Optional.of(user));
    }

    @AfterEach
    public void tearDown() {
        securityUtils.close();
    }

    private PasswordUpdateDTO passwordDto(String oldPassword, String newPassword, String confirmPassword) {
        PasswordUpdateDTO dto = new PasswordUpdateDTO();
        dto.setOldPassword(oldPassword);
        dto.setNewPassword(newPassword);
        dto.setConfirmPassword(confirmPassword);
        return dto;
    }

    private UsernameUpdateDTO usernameDto(String newUsername) {
        UsernameUpdateDTO dto = new UsernameUpdateDTO();
        dto.setNewUsername(newUsername);
        return dto;
    }

    @Test
    public void testShowProfile() throws Exception {
        when(flashcardService.countFlashcardsByUserId(user.getId())).thenReturn(5);

        mockMvc.perform(get("/profile").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("user", user))
                .andExpect(model().attribute("countFlashcards", 5))
                .andExpect(model().attributeExists("usernameUpdateDTO"))
                .andExpect(model().attributeExists("passwordUpdateDTO"));
    }

    @Test
    public void testUpdateUsernameSuccess() throws Exception {
        when(userService.findByUsername("user2")).thenReturn(Optional.empty());

        mockMvc.perform(post("/updateUsername")
                        .with(csrf())
                        .flashAttr("usernameUpdateDTO", usernameDto("user2"))
                        .flashAttr("passwordUpdateDTO", new PasswordUpdateDTO()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("usernameSuccess"));

        verify(userService, times(1)).updateUsernameAndRefreshAuthentication(user, "user2");
    }

    @Test
    public void testUpdateUsernameUsernameAlreadyExists() throws Exception {
        when(userService.findByUsername("existingUser")).thenReturn(Optional.of(new User()));

        mockMvc.perform(post("/updateUsername")
                        .with(csrf())
                        .flashAttr("usernameUpdateDTO", usernameDto("existingUser"))
                        .flashAttr("passwordUpdateDTO", new PasswordUpdateDTO()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeHasFieldErrors("usernameUpdateDTO", "newUsername"));

        verify(userService, never()).updateUsernameAndRefreshAuthentication(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "user_name", "user 1", "waytoolongusername1"})
    public void testUpdateUsernameInvalid(String newUsername) throws Exception {
        mockMvc.perform(post("/updateUsername")
                        .with(csrf())
                        .flashAttr("usernameUpdateDTO", usernameDto(newUsername))
                        .flashAttr("passwordUpdateDTO", new PasswordUpdateDTO()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeHasFieldErrors("usernameUpdateDTO", "newUsername"));

        verify(userService, never()).updateUsernameAndRefreshAuthentication(any(), any());
    }

    @Test
    public void testUpdatePasswordSuccess() throws Exception {
        when(passwordEncoder.matches(OLD_PASSWORD, ENCODED_OLD_PASSWORD)).thenReturn(true);

        mockMvc.perform(post("/updatePassword")
                        .with(csrf())
                        .flashAttr("passwordUpdateDTO", passwordDto(OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD))
                        .flashAttr("usernameUpdateDTO", new UsernameUpdateDTO()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("passwordSuccess"));

        verify(userService, times(1)).updatePassword(user, NEW_PASSWORD);
    }

    @Test
    public void testUpdatePasswordOldPasswordIncorrect() throws Exception {
        when(passwordEncoder.matches("wrongOldPassword", ENCODED_OLD_PASSWORD)).thenReturn(false);

        mockMvc.perform(post("/updatePassword")
                        .with(csrf())
                        .flashAttr("passwordUpdateDTO", passwordDto("wrongOldPassword", NEW_PASSWORD, NEW_PASSWORD))
                        .flashAttr("usernameUpdateDTO", new UsernameUpdateDTO()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeHasFieldErrors("passwordUpdateDTO", "oldPassword"));

        verify(userService, never()).updatePassword(any(), any());
    }

    @Test
    public void testUpdatePasswordNewAndConfirmPasswordDoNotMatch() throws Exception {
        when(passwordEncoder.matches(OLD_PASSWORD, ENCODED_OLD_PASSWORD)).thenReturn(true);

        mockMvc.perform(post("/updatePassword")
                        .with(csrf())
                        .flashAttr("passwordUpdateDTO",
                                passwordDto(OLD_PASSWORD, NEW_PASSWORD, "DifferentPassword.3"))
                        .flashAttr("usernameUpdateDTO", new UsernameUpdateDTO()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeHasFieldErrors("passwordUpdateDTO", "confirmPassword"));

        verify(userService, never()).updatePassword(any(), any());
    }

    @Test
    public void testUpdatePasswordEmptyConfirmPassword() throws Exception {
        when(passwordEncoder.matches(OLD_PASSWORD, ENCODED_OLD_PASSWORD)).thenReturn(true);

        mockMvc.perform(post("/updatePassword")
                        .with(csrf())
                        .flashAttr("passwordUpdateDTO", passwordDto(OLD_PASSWORD, NEW_PASSWORD, ""))
                        .flashAttr("usernameUpdateDTO", new UsernameUpdateDTO()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeHasFieldErrors("passwordUpdateDTO", "confirmPassword"));

        verify(userService, never()).updatePassword(any(), any());
    }

    @Test
    public void testUpdatePasswordNewPasswordTooLong() throws Exception {
        String tooLong = "NewPassword.1234567890";
        when(passwordEncoder.matches(OLD_PASSWORD, ENCODED_OLD_PASSWORD)).thenReturn(true);

        mockMvc.perform(post("/updatePassword")
                        .with(csrf())
                        .flashAttr("passwordUpdateDTO", passwordDto(OLD_PASSWORD, tooLong, tooLong))
                        .flashAttr("usernameUpdateDTO", new UsernameUpdateDTO()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeHasFieldErrors("passwordUpdateDTO", "newPassword"));

        verify(userService, never()).updatePassword(any(), any());
    }

    @Test
    public void testUpdatePasswordNewPasswordNotValid() throws Exception {
        when(passwordEncoder.matches(OLD_PASSWORD, ENCODED_OLD_PASSWORD)).thenReturn(true);

        mockMvc.perform(post("/updatePassword")
                        .with(csrf())
                        .flashAttr("passwordUpdateDTO", passwordDto(OLD_PASSWORD, "pass", "pass"))
                        .flashAttr("usernameUpdateDTO", new UsernameUpdateDTO()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attributeHasFieldErrors("passwordUpdateDTO", "newPassword"));

        verify(userService, never()).updatePassword(any(), any());
    }

    @Test
    public void testUpdateApiKey() throws Exception {
        mockMvc.perform(get("/updateApiKey").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        InOrder inOrder = inOrder(userService);
        inOrder.verify(userService).updateApiKey(user);
        inOrder.verify(userService).save(user);
    }
}