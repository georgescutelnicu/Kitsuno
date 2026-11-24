package com.kitsuno.dao;

import com.kitsuno.entity.Flashcard;
import com.kitsuno.entity.Kanji;
import com.kitsuno.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ComponentScan(basePackages = "com.kitsuno.dao")
@Sql(scripts = "/flashcard_data.sql")
class FlashcardDAOImplTest {

    @Autowired
    private FlashcardDAOImpl flashcardDAO;

    @Autowired
    private KanjiDAOImpl kanjiDAO;

    @Autowired
    private UserDAOImpl userDAO;

    @Autowired
    private EntityManager entityManager;

    @Test
    void testSaveFlashcard() {
        Kanji kanji = kanjiDAO.findKanjiById(3);
        User user = userDAO.findById(1).orElseThrow();

        Flashcard flashcard = new Flashcard(
                new String[]{"ひと person"},
                "Flashcard note for 人",
                kanji,
                user
        );

        flashcardDAO.saveFlashcard(flashcard);
        entityManager.flush();
        entityManager.clear();

        Flashcard savedFlashcard = flashcardDAO.getFlashcardById(flashcard.getId());

        assertThat(flashcard.getId()).isPositive();
        assertThat(savedFlashcard).isNotNull().isNotSameAs(flashcard);
        assertThat(savedFlashcard.getKanji().getCharacter()).isEqualTo("人");
        assertThat(savedFlashcard.getUser().getUsername()).isEqualTo("user1");
        assertThat(savedFlashcard.getVocabulary()).containsExactly("ひと person");
        assertThat(savedFlashcard.getNotes()).isEqualTo("Flashcard note for 人");
        assertThat(flashcardDAO.countFlashcardsByUserId(1)).isEqualTo(3);
    }

    @Test
    void testSaveFlashcardUpdatesExistingFlashcard() {
        Flashcard existing = flashcardDAO.getFlashcardById(1);

        Flashcard updated = new Flashcard(
                new String[]{"ひ day", "ひあさ morning sun"},
                "Updated note",
                existing.getKanji(),
                existing.getUser()
        );
        updated.setId(1);

        flashcardDAO.saveFlashcard(updated);
        entityManager.flush();
        entityManager.clear();

        Flashcard reloaded = flashcardDAO.getFlashcardById(1);

        assertThat(reloaded.getVocabulary()).containsExactly("ひ day", "ひあさ morning sun");
        assertThat(reloaded.getNotes()).isEqualTo("Updated note");
        assertThat(reloaded.getKanji().getCharacter()).isEqualTo("日");
        assertThat(reloaded.getUser().getUsername()).isEqualTo("user1");
        assertThat(flashcardDAO.countFlashcardsByUserId(1)).isEqualTo(2);
    }

    @Test
    void testGetFlashcardByIdExisting() {
        Flashcard flashcard = flashcardDAO.getFlashcardById(1);

        assertThat(flashcard).isNotNull();
        assertThat(flashcard.getKanji()).isEqualTo(kanjiDAO.findKanjiById(1));
        assertThat(flashcard.getUser()).isEqualTo(userDAO.findById(1).orElseThrow());
        assertThat(flashcard.getVocabulary()).containsExactly("ひあさ morning sun");
        assertThat(flashcard.getNotes()).isEqualTo("Flashcard note for 日");
    }

    @Test
    void testGetFlashcardByIdNonExisting() {
        Flashcard flashcard = flashcardDAO.getFlashcardById(999);

        assertThat(flashcard).isNull();
    }

    @Test
    void testGetAllFlashcardsByUserId() {
        List<Flashcard> flashcards = flashcardDAO.getAllFlashcardsByUserId(1);

        assertThat(flashcards).hasSize(2);
        assertThat(flashcards).extracting(Flashcard::getId)
                .containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void testGetAllFlashcardsByUserIdOnlyReturnsThatUsersFlashcards() {
        List<Flashcard> flashcards = flashcardDAO.getAllFlashcardsByUserId(2);

        assertThat(flashcards).extracting(Flashcard::getId).containsExactly(3);
    }

    @Test
    void testGetAllFlashcardsByUserIdUnknownUser() {
        assertThat(flashcardDAO.getAllFlashcardsByUserId(999)).isEmpty();
    }

    @Test
    void testCountFlashcardsByUserId() {
        int count = flashcardDAO.countFlashcardsByUserId(1);

        assertThat(count).isEqualTo(2);
    }

    @Test
    void testCountFlashcardsByUserIdOtherAndUnknownUser() {
        assertThat(flashcardDAO.countFlashcardsByUserId(2)).isEqualTo(1);
        assertThat(flashcardDAO.countFlashcardsByUserId(999)).isZero();
    }

    @Test
    void testGetFlashcardByUserIdAndId() {
        Flashcard flashcard = flashcardDAO.getFlashcardByUserIdAndId(1, 1);

        assertThat(flashcard).isNotNull();
        assertThat(flashcard.getKanji()).isEqualTo(kanjiDAO.findKanjiById(1));
        assertThat(flashcard.getUser()).isEqualTo(userDAO.findById(1).orElseThrow());
        assertThat(flashcard.getVocabulary()).containsExactly("ひあさ morning sun");
        assertThat(flashcard.getNotes()).isEqualTo("Flashcard note for 日");
    }

    @Test
    void testGetFlashcardByUserIdAndIdBelongingToAnotherUser() {
        assertThat(flashcardDAO.getFlashcardByUserIdAndId(2, 1)).isNull();
    }

    @Test
    void testGetFlashcardByUserIdAndIdNonExisting() {
        assertThat(flashcardDAO.getFlashcardByUserIdAndId(1, 999)).isNull();
    }

    @Test
    void testGetFlashcardByUserIdAndKanji() {
        Flashcard flashcard = flashcardDAO.getFlashcardByUserIdAndKanji(1, "日");

        assertThat(flashcard).isNotNull();
        assertThat(flashcard.getKanji()).isEqualTo(kanjiDAO.findKanjiById(1));
        assertThat(flashcard.getUser()).isEqualTo(userDAO.findById(1).orElseThrow());
        assertThat(flashcard.getVocabulary()).containsExactly("ひあさ morning sun");
        assertThat(flashcard.getNotes()).isEqualTo("Flashcard note for 日");
    }

    @Test
    void testGetFlashcardByUserIdAndKanjiReturnsTheRequestedUsersFlashcard() {
        Flashcard flashcard = flashcardDAO.getFlashcardByUserIdAndKanji(2, "日");

        assertThat(flashcard).isNotNull();
        assertThat(flashcard.getId()).isEqualTo(3);
        assertThat(flashcard.getUser().getUsername()).isEqualTo("user2");
        assertThat(flashcard.getVocabulary()).containsExactly("ひさし long time");
    }

    @Test
    void testGetFlashcardByUserIdAndKanjiUserHasNoFlashcardForIt() {
        assertThat(flashcardDAO.getFlashcardByUserIdAndKanji(1, "月")).isNull();
        assertThat(flashcardDAO.getFlashcardByUserIdAndKanji(2, "月")).isNull();
        assertThat(flashcardDAO.getFlashcardByUserIdAndKanji(1, "人")).isNotNull();
    }

    @Test
    void testGetFlashcardByUserIdAndKanjiNonExistingKanji() {
        assertThat(flashcardDAO.getFlashcardByUserIdAndKanji(1, "X")).isNull();
    }

    @Test
    void testDeleteFlashcardExisting() {
        flashcardDAO.deleteFlashcard(1);
        entityManager.flush();
        entityManager.clear();

        Flashcard flashcard = flashcardDAO.getFlashcardById(1);

        assertThat(flashcard).isNull();
        assertThat(flashcardDAO.getAllFlashcardsByUserId(1)).extracting(Flashcard::getId).containsExactly(2);
        assertThat(flashcardDAO.getAllFlashcardsByUserId(2)).extracting(Flashcard::getId).containsExactly(3);
    }

    @Test
    void testDeleteFlashcardDoesNotDeleteTheKanjiOrUser() {
        flashcardDAO.deleteFlashcard(1);
        entityManager.flush();
        entityManager.clear();

        assertThat(kanjiDAO.findKanjiById(1)).isNotNull();
        assertThat(userDAO.findById(1)).isPresent();
    }

    @Test
    void testDeleteFlashcardNonExisting() {
        flashcardDAO.deleteFlashcard(999);
        entityManager.flush();
        entityManager.clear();

        Flashcard flashcard = flashcardDAO.getFlashcardById(999);

        assertThat(flashcard).isNull();
        assertThat(flashcardDAO.countFlashcardsByUserId(1)).isEqualTo(2);
        assertThat(flashcardDAO.countFlashcardsByUserId(2)).isEqualTo(1);
    }
}