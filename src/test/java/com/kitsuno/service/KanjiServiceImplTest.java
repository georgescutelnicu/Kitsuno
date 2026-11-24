package com.kitsuno.service;

import com.kitsuno.dao.KanjiDAO;
import com.kitsuno.entity.Kanji;
import com.kitsuno.exception.rest.CharacterNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KanjiServiceImplTest {

    @Mock
    private KanjiDAO kanjiDAO;

    @InjectMocks
    private KanjiServiceImpl kanjiService;

    private Kanji kanji(String character, int grade) {
        return new Kanji(character, 4, grade, "meaning", new String[]{"オン"}, new String[]{"くん"},
                "<svg>...</svg>", new String[]{"vocab"});
    }

    @Test
    void testFindKanjiById() {
        Kanji kanji = kanji("日", 1);
        when(kanjiDAO.findKanjiById(1)).thenReturn(kanji);

        assertThat(kanjiService.findKanjiById(1)).isSameAs(kanji);
    }

    @Test
    void testFindKanjiByIdNotFound() {
        when(kanjiDAO.findKanjiById(999)).thenReturn(null);

        assertThatThrownBy(() -> kanjiService.findKanjiById(999))
                .isInstanceOf(CharacterNotFoundException.class)
                .hasMessage("Kanji character not found for id: 999");
    }

    @Test
    void testFindKanjiByCharacter() {
        Kanji kanji = kanji("日", 1);
        when(kanjiDAO.findKanjiByCharacter("日")).thenReturn(kanji);

        assertThat(kanjiService.findKanjiByCharacter("日")).isSameAs(kanji);
    }

    @Test
    void testFindKanjiByCharacterNotFound() {
        when(kanjiDAO.findKanjiByCharacter("X")).thenReturn(null);

        assertThatThrownBy(() -> kanjiService.findKanjiByCharacter("X"))
                .isInstanceOf(CharacterNotFoundException.class)
                .hasMessage("Kanji character not found: X");
    }

    @Test
    void testFindAll() {
        List<Kanji> kanjiList = List.of(kanji("日", 1), kanji("月", 1));
        when(kanjiDAO.findAll()).thenReturn(kanjiList);

        assertThat(kanjiService.findAll()).isSameAs(kanjiList);
    }

    @Test
    void testFindAllGrades() {
        when(kanjiDAO.findAllGrades()).thenReturn(List.of(1, 2));

        assertThat(kanjiService.findAllGrades()).containsExactly(1, 2);
    }

    @Test
    void testFindAllByGrade() {
        List<Kanji> kanjiList = List.of(kanji("日", 1), kanji("月", 1));
        when(kanjiDAO.findAllByGrade(1)).thenReturn(kanjiList);

        assertThat(kanjiService.findAllByGrade(1)).isSameAs(kanjiList);
    }

    @Test
    void testFindAllByGradeNoneFound() {
        when(kanjiDAO.findAllByGrade(99)).thenReturn(List.of());

        assertThatThrownBy(() -> kanjiService.findAllByGrade(99))
                .isInstanceOf(CharacterNotFoundException.class)
                .hasMessage("Kanji characters not found for grade: 99");
    }

    @Test
    void testFindAllGroupedByGradeGroupsAndSortsByGrade() {
        List<Kanji> fromDao = new ArrayList<>(List.of(kanji("人", 2), kanji("日", 1), kanji("月", 1)));
        when(kanjiDAO.findAll()).thenReturn(fromDao);

        Map<Integer, List<Kanji>> result = kanjiService.findAllGroupedByGrade();

        assertThat(result.keySet()).containsExactly(1, 2);
        assertThat(result.get(1)).extracting(Kanji::getCharacter).containsExactly("日", "月");
        assertThat(result.get(2)).extracting(Kanji::getCharacter).containsExactly("人");
    }

    @Test
    void testFindAllGroupedByGradeSingleGrade() {
        when(kanjiDAO.findAll()).thenReturn(new ArrayList<>(List.of(kanji("日", 1), kanji("月", 1))));

        Map<Integer, List<Kanji>> result = kanjiService.findAllGroupedByGrade();

        assertThat(result).hasSize(1);
        assertThat(result.get(1)).extracting(Kanji::getCharacter).containsExactly("日", "月");
    }

    @Test
    void testFindAllGroupedByGradeEmpty() {
        when(kanjiDAO.findAll()).thenReturn(new ArrayList<>());

        assertThat(kanjiService.findAllGroupedByGrade()).isEmpty();
    }
}