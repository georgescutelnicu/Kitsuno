package com.kitsuno.utils;

import com.kitsuno.dto.PasswordUpdateDTO;
import com.kitsuno.dto.UsernameUpdateDTO;
import com.kitsuno.entity.User;
import com.kitsuno.service.FlashcardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileUtilsTest {

    @Mock
    private FlashcardService flashcardService;

    private User userWithId(int id) {
        User user = new User("user1", "user1@example.com", "x".repeat(60), true);
        user.setId(id);
        return user;
    }

    @Test
    void testPopulateProfileModel() {
        User user = userWithId(7);
        UsernameUpdateDTO usernameUpdateDTO = new UsernameUpdateDTO();
        PasswordUpdateDTO passwordUpdateDTO = new PasswordUpdateDTO();
        when(flashcardService.countFlashcardsByUserId(7)).thenReturn(12);
        Model model = new ExtendedModelMap();

        ProfileUtils.populateProfileModel(model, user, flashcardService, usernameUpdateDTO, passwordUpdateDTO);

        assertThat(model.asMap()).containsOnlyKeys("user", "countFlashcards", "usernameUpdateDTO",
                "passwordUpdateDTO");
        assertThat(model.getAttribute("user")).isSameAs(user);
        assertThat(model.getAttribute("countFlashcards")).isEqualTo(12);
        assertThat(model.getAttribute("usernameUpdateDTO")).isSameAs(usernameUpdateDTO);
        assertThat(model.getAttribute("passwordUpdateDTO")).isSameAs(passwordUpdateDTO);
    }

    @Test
    void testPopulateProfileModelCountsOnlyTheAuthenticatedUsersFlashcards() {
        when(flashcardService.countFlashcardsByUserId(7)).thenReturn(0);

        ProfileUtils.populateProfileModel(new ExtendedModelMap(), userWithId(7), flashcardService,
                new UsernameUpdateDTO(), new PasswordUpdateDTO());

        verify(flashcardService).countFlashcardsByUserId(7);
        verifyNoMoreInteractions(flashcardService);
    }
}