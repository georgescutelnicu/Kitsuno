package com.kitsuno.controller;

import com.kitsuno.dto.UserDTO;
import com.kitsuno.entity.User;
import com.kitsuno.service.UserService;
import com.kitsuno.testutils.MockUserDetailsArgumentResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    private UserDTO validUser() {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("user1");
        userDTO.setEmail("user1@example.com");
        userDTO.setPassword("hashedpassword.1");
        userDTO.setConfirmPassword("hashedpassword.1");
        return userDTO;
    }

    private MockMvc standaloneMockMvc(boolean authenticated) {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("classpath:/templates/");
        viewResolver.setSuffix(".html");

        return MockMvcBuilders.standaloneSetup(new AuthController(userService))
                .setCustomArgumentResolvers(new MockUserDetailsArgumentResolver(authenticated))
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void testShowRegistrationForm() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("user"));
    }

    @Test
    void testRegisterUserValid() throws Exception {
        UserDTO userDTO = validUser();

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .flashAttr("user", userDTO))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("verificationMessage"));

        verify(userService, times(1)).registerUser(eq(userDTO), any(BindingResult.class));
    }

    @Test
    void testRegisterUserInvalidPassword() throws Exception {
        UserDTO userDTO = validUser();
        userDTO.setPassword("hashedpassword1");
        userDTO.setConfirmPassword("hashedpassword1");

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .flashAttr("user", userDTO))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("user", "password"));
    }

    @Test
    void testRegisterUserPasswordMismatch() throws Exception {
        UserDTO userDTO = validUser();
        userDTO.setConfirmPassword("hashedpassword.2");

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .flashAttr("user", userDTO))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("user", "confirmPassword", "passwordConfirmed"));
    }

    @Test
    void testRegisterUserEmptyForm() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "")
                        .param("email", "")
                        .param("password", "")
                        .param("confirmPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("user",
                        "username", "email", "password", "confirmPassword"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "user_name", "user 1", "waytoolongusername1"})
    void testRegisterUserInvalidUsername(String username) throws Exception {
        UserDTO userDTO = validUser();
        userDTO.setUsername(username);

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .flashAttr("user", userDTO))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("user", "username"));
    }

    @Test
    void testRegisterUserPasswordTooShort() throws Exception {
        UserDTO userDTO = validUser();
        userDTO.setPassword("a.1");
        userDTO.setConfirmPassword("a.1");

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .flashAttr("user", userDTO))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("user", "password"));
    }

    @Test
    void testRegisterUserUsernameExists() throws Exception {
        User existingUser = new User();
        existingUser.setUsername("user1");

        when(userService.findByUsername("user1")).thenReturn(Optional.of(existingUser));

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .flashAttr("user", validUser()))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("user", "username"));
    }

    @Test
    void testRegisterUserEmailExists() throws Exception {
        User existingUser = new User();
        existingUser.setEmail("user1@example.com");

        when(userService.findByEmail("user1@example.com")).thenReturn(Optional.of(existingUser));

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .flashAttr("user", validUser()))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("user", "email"));
    }

    @Test
    void testVerifySuccess() throws Exception {
        when(userService.verifyUser("valid-token")).thenReturn(true);

        mockMvc.perform(get("/verify").param("token", "valid-token"))
                .andExpect(status().isOk())
                .andExpect(view().name("verify"))
                .andExpect(model().attribute("message", containsString("Congratulations")));
    }

    @Test
    void testVerifyFailure() throws Exception {
        when(userService.verifyUser("bad-token")).thenReturn(false);

        mockMvc.perform(get("/verify").param("token", "bad-token"))
                .andExpect(status().isOk())
                .andExpect(view().name("verify"))
                .andExpect(model().attribute("message", containsString("couldn't verify")));
    }

    @Test
    void testVerifyMissingToken() throws Exception {
        mockMvc.perform(get("/verify"))
                .andExpect(status().isOk())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("statusCode", 404))
                .andExpect(model().attribute("errorMessage", "Resource not found"));
    }

    @Test
    void testShowResendVerificationForm() throws Exception {
        mockMvc.perform(get("/resend-verification"))
                .andExpect(status().isOk())
                .andExpect(view().name("resend-verification"))
                .andExpect(model().attributeExists("verificationTokenUpdateDTO"));
    }

    @Test
    void testResendVerificationEmailValid() throws Exception {
        mockMvc.perform(post("/resend-verification")
                        .with(csrf())
                        .param("email", "user1@example.com"))
                .andExpect(status().isOk())
                .andExpect(view().name("resend-verification"))
                .andExpect(model().attributeExists("message"));

        verify(userService, times(1)).updateVerificationToken("user1@example.com");
    }

    @Test
    void testResendVerificationEmailEmpty() throws Exception {
        mockMvc.perform(post("/resend-verification")
                        .with(csrf())
                        .param("email", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("resend-verification"))
                .andExpect(model().attributeHasFieldErrors("verificationTokenUpdateDTO", "email"));
    }

    @Test
    void testResendVerificationEmailInvalid() throws Exception {
        mockMvc.perform(post("/resend-verification")
                        .with(csrf())
                        .param("email", "not-an-email"))
                .andExpect(status().isOk())
                .andExpect(view().name("resend-verification"))
                .andExpect(model().attributeHasFieldErrors("verificationTokenUpdateDTO", "email"))
                .andExpect(model().attributeDoesNotExist("message"));
    }

    @Test
    void testShowLoginFormAuthenticated() throws Exception {
        standaloneMockMvc(true)
                .perform(get("/login"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logout"));
    }

    @Test
    void testShowLoginFormUnauthenticated() throws Exception {
        standaloneMockMvc(false)
                .perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void testShowLogoutForm() throws Exception {
        mockMvc.perform(get("/logout"))
                .andExpect(status().isOk())
                .andExpect(view().name("logout"));
    }
}