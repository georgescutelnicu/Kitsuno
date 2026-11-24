package com.kitsuno.service;

import com.kitsuno.dao.FlashcardDAO;
import com.kitsuno.dto.FlashcardDTO;
import com.kitsuno.entity.Flashcard;
import com.kitsuno.entity.Kanji;
import com.kitsuno.entity.User;
import com.kitsuno.exception.rest.CharacterNotFoundException;
import com.kitsuno.exception.rest.FlashcardNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FlashcardServiceImplTest {

    @Mock
    private FlashcardDAO flashcardDAO;

    @Mock
    private KanjiService kanjiService;

    @Mock
    private UserService userService;

    @InjectMocks
    private FlashcardServiceImpl flashcardService;

    private Kanji kanji;
    private User user;
    private FlashcardDTO flashcardDTO;

    @BeforeEach
    void setup() {
        kanji = new Kanji("日", 4, 1, "day, sun, Japan, counter for days",
                new String[]{"ニチ", "ジツ"}, new String[]{"ひ", "-び", "-か"},
                "<svg>...</svg>", new String[]{"毎日 【まいにち】every day"});
        kanji.setId(1);

        user = new User("user1", "user1@example.com", "x".repeat(60), true);
        user.setId(1);

        flashcardDTO = new FlashcardDTO();
        flashcardDTO.setVocabWord1("ひあさ");
        flashcardDTO.setVocabMeaning1("morning sun");
        flashcardDTO.setVocabWord2("あさ");
        flashcardDTO.setVocabMeaning2("morning");
        flashcardDTO.setNotes("Flashcard note for 日");
        flashcardDTO.setKanjiId(1);
    }

    @Test
    void testSaveOrUpdateFlashcardCreatesNewFlashcard() {
        when(flashcardDAO.getFlashcardByUserIdAndKanji(1, "日")).thenReturn(null);
        when(kanjiService.findKanjiById(1)).thenReturn(kanji);
        when(userService.findById(1)).thenReturn(Optional.of(user));

        flashcardService.saveOrUpdateFlashcard(flashcardDTO, 1, "日");

        ArgumentCaptor<Flashcard> captor = ArgumentCaptor.forClass(Flashcard.class);
        verify(flashcardDAO).saveFlashcard(captor.capture());

        Flashcard saved = captor.getValue();
        assertThat(saved.getId()).isZero();
        assertThat(saved.getKanji()).isSameAs(kanji);
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getVocabulary()).containsExactly("ひあさ morning sun", "あさ morning");
        assertThat(saved.getNotes()).isEqualTo("Flashcard note for 日");
    }

    @Test
    void testSaveOrUpdateFlashcardUpdatesTheExistingFlashcard() {
        Flashcard existing = new Flashcard(new String[]{"old word"}, "old note", kanji, user);
        existing.setId(7);

        when(flashcardDAO.getFlashcardByUserIdAndKanji(1, "日")).thenReturn(existing);
        when(kanjiService.findKanjiById(1)).thenReturn(kanji);
        when(userService.findById(1)).thenReturn(Optional.of(user));

        flashcardService.saveOrUpdateFlashcard(flashcardDTO, 1, "日");

        ArgumentCaptor<Flashcard> captor = ArgumentCaptor.forClass(Flashcard.class);
        verify(flashcardDAO).saveFlashcard(captor.capture());

        assertThat(captor.getValue()).isSameAs(existing);
        assertThat(existing.getId()).isEqualTo(7);
        assertThat(existing.getVocabulary()).containsExactly("ひあさ morning sun", "あさ morning");
        assertThat(existing.getNotes()).isEqualTo("Flashcard note for 日");
    }

    @Test
    void testSaveOrUpdateFlashcardKanjiNotFound() {
        when(flashcardDAO.getFlashcardByUserIdAndKanji(1, "日")).thenReturn(null);
        when(kanjiService.findKanjiById(1)).thenThrow(new CharacterNotFoundException("Kanji character not found for id: 1"));

        assertThatThrownBy(() -> flashcardService.saveOrUpdateFlashcard(flashcardDTO, 1, "日"))
                .isInstanceOf(CharacterNotFoundException.class);

        verifyNoInteractions(userService);
        verify(flashcardDAO, never()).saveFlashcard(any());
    }

    @Test
    void testSaveOrUpdateFlashcardUserNotFound() {
        when(flashcardDAO.getFlashcardByUserIdAndKanji(1, "日")).thenReturn(null);
        when(kanjiService.findKanjiById(1)).thenReturn(kanji);
        when(userService.findById(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> flashcardService.saveOrUpdateFlashcard(flashcardDTO, 1, "日"))
                .isInstanceOf(NoSuchElementException.class);

        verify(flashcardDAO, never()).saveFlashcard(any());
    }

    @Test
    void testGetFlashcardById() {
        Flashcard flashcard = new Flashcard();
        when(flashcardDAO.getFlashcardById(1)).thenReturn(flashcard);

        assertThat(flashcardService.getFlashcardById(1)).isSameAs(flashcard);
    }

    @Test
    void testGetFlashcardByIdNonExistingReturnsNull() {
        when(flashcardDAO.getFlashcardById(999)).thenReturn(null);

        assertThat(flashcardService.getFlashcardById(999)).isNull();
    }

    @Test
    void testGetAllFlashcardsByUserId() {
        List<Flashcard> flashcards = List.of(new Flashcard(), new Flashcard());
        when(flashcardDAO.getAllFlashcardsByUserId(1)).thenReturn(flashcards);

        assertThat(flashcardService.getAllFlashcardsByUserId(1)).isSameAs(flashcards);
    }

    @Test
    void testCountFlashcardsByUserId() {
        when(flashcardDAO.countFlashcardsByUserId(1)).thenReturn(5);

        assertThat(flashcardService.countFlashcardsByUserId(1)).isEqualTo(5);
    }

    @Test
    void testGetFlashcardByUserAndKanji() {
        Flashcard flashcard = new Flashcard();
        when(flashcardDAO.getFlashcardByUserIdAndKanji(1, "日")).thenReturn(flashcard);

        assertThat(flashcardService.getFlashcardByUserAndKanji(1, "日")).isSameAs(flashcard);
    }

    @Test
    void testGetFlashcardByUserAndKanjiNonExistingReturnsNull() {
        when(flashcardDAO.getFlashcardByUserIdAndKanji(1, "日")).thenReturn(null);

        assertThat(flashcardService.getFlashcardByUserAndKanji(1, "日")).isNull();
    }

    @Test
    void testGetFlashcardByUserAndId() {
        Flashcard flashcard = new Flashcard();
        when(flashcardDAO.getFlashcardByUserIdAndId(1, 2)).thenReturn(flashcard);

        assertThat(flashcardService.getFlashcardByUserAndId(1, 2)).isSameAs(flashcard);
    }

    @Test
    void testGetFlashcardByUserAndIdNotFound() {
        when(flashcardDAO.getFlashcardByUserIdAndId(1, 999)).thenReturn(null);

        assertThatThrownBy(() -> flashcardService.getFlashcardByUserAndId(1, 999))
                .isInstanceOf(FlashcardNotFoundException.class)
                .hasMessage("Flashcard with id 999 was not found for the current user");
    }

    @Test
    void testDeleteFlashcard() {
        when(flashcardDAO.getFlashcardById(1)).thenReturn(new Flashcard());

        flashcardService.deleteFlashcard(1);

        verify(flashcardDAO).deleteFlashcard(1);
    }

    @Test
    void testDeleteFlashcardNotFound() {
        when(flashcardDAO.getFlashcardById(999)).thenReturn(null);

        assertThatThrownBy(() -> flashcardService.deleteFlashcard(999))
                .isInstanceOf(FlashcardNotFoundException.class)
                .hasMessage("Flashcard with id 999 was not found for the current user");

        verify(flashcardDAO, never()).deleteFlashcard(999);
    }
}