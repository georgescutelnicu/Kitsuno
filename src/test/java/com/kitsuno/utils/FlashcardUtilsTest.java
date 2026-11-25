package com.kitsuno.utils;

import com.kitsuno.dto.FlashcardDTO;
import com.kitsuno.dto.FlashcardResponseDTO;
import com.kitsuno.entity.Flashcard;
import com.kitsuno.entity.Kanji;
import com.kitsuno.entity.User;
import com.kitsuno.exception.rest.FlashcardAlreadyExistsException;
import com.kitsuno.exception.rest.FlashcardNotFoundException;
import com.kitsuno.service.FlashcardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FlashcardUtilsTest {

    private FlashcardService flashcardService;
    private Flashcard flashcard;

    @BeforeEach
    void setup() {
        flashcardService = mock(FlashcardService.class);

        Kanji kanji = new Kanji("日", 4, 1, "day, sun, Japan, counter for days",
                new String[]{"ニチ", "ジツ"},
                new String[]{"ひ", "-び", "-か"},
                "<svg>...</svg>",
                new String[]{"毎日 【まいにち】every day"});
        User user = new User("user1", "user1@example.com", "hashedpassword1", true);

        flashcard = new Flashcard(new String[]{"ひあさ morning sun"}, "Flashcard note for 日", kanji, user);
        flashcard.setId(5);
    }

    @Test
    void testToDTO() {
        FlashcardResponseDTO dto = FlashcardUtils.toDTO(flashcard);

        assertEquals(5, dto.getId());
        assertEquals("日", dto.getKanjiCharacter());
        assertEquals(1, dto.getKanjiGrade());
        assertEquals("day, sun, Japan, counter for days", dto.getKanjiMeanings());
        assertArrayEquals(new String[]{"ニチ", "ジツ"}, dto.getOnyomiReadings());
        assertArrayEquals(new String[]{"ひ", "-び", "-か"}, dto.getKunyomiReadings());
        assertArrayEquals(new String[]{"ひあさ morning sun"}, dto.getVocabulary());
        assertEquals("Flashcard note for 日", dto.getNotes());
    }

    @Test
    void testValidateVocabPairsValid() {
        FlashcardDTO dto = new FlashcardDTO();
        dto.setVocabWord3("あさ");
        dto.setVocabMeaning3("morning");

        assertDoesNotThrow(() -> FlashcardUtils.validateVocabPairs(dto));
    }

    @Test
    void testValidateVocabPairsEmpty() {
        FlashcardDTO dto = new FlashcardDTO();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> FlashcardUtils.validateVocabPairs(dto));

        assertEquals("Flashcard must have at least one vocabulary word and meaning pair.",
                exception.getMessage());
    }

    @Test
    void testValidateVocabPairsWordWithoutMeaning() {
        FlashcardDTO dto = new FlashcardDTO();
        dto.setVocabWord1("あさ");

        assertThrows(IllegalArgumentException.class, () -> FlashcardUtils.validateVocabPairs(dto));
    }

    @Test
    void testCheckFlashcardExistsWhenNoneExists() {
        when(flashcardService.getFlashcardByUserAndKanji(1, "日")).thenReturn(null);

        assertDoesNotThrow(() -> FlashcardUtils.checkFlashcardExists("日", 1, flashcardService));
    }

    @Test
    void testCheckFlashcardExistsWhenAlreadyExists() {
        when(flashcardService.getFlashcardByUserAndKanji(1, "日")).thenReturn(flashcard);

        FlashcardAlreadyExistsException exception = assertThrows(FlashcardAlreadyExistsException.class,
                () -> FlashcardUtils.checkFlashcardExists("日", 1, flashcardService));

        assertEquals("Flashcard with kanji character 日 already exists for the current user. " +
                "Try to update it instead.", exception.getMessage());
    }

    @Test
    void testCheckFlashcardExistsForUpdateWhenFound() {
        when(flashcardService.getFlashcardByUserAndId(1, 5)).thenReturn(flashcard);

        assertDoesNotThrow(() -> FlashcardUtils.checkFlashcardExistsForUpdate(5, 1, flashcardService));
    }

    @Test
    void testCheckFlashcardExistsForUpdateNotFound() {
        when(flashcardService.getFlashcardByUserAndId(1, 999)).thenReturn(null);

        FlashcardNotFoundException exception = assertThrows(FlashcardNotFoundException.class,
                () -> FlashcardUtils.checkFlashcardExistsForUpdate(999, 1, flashcardService));

        assertEquals("Flashcard with id 999 was not found for the current user.", exception.getMessage());
        verify(flashcardService, times(1)).getFlashcardByUserAndId(1, 999);
    }
}