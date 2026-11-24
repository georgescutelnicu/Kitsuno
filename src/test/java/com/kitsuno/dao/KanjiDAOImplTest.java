package com.kitsuno.dao;

import com.kitsuno.entity.Kanji;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ComponentScan(basePackages = "com.kitsuno.dao")
@Sql(scripts = "/kanji_data.sql")
class KanjiDAOImplTest {

    @Autowired
    private KanjiDAO kanjiDAO;

    @Test
    void testFindKanjiByIdExisting() {
        Kanji result = kanjiDAO.findKanjiById(1);

        assertThat(result).isNotNull();
        assertThat(result.getCharacter()).isEqualTo("日");
        assertThat(result.getGrade()).isEqualTo(1);
    }

    @Test
    void testFindKanjiByIdMapsAllColumns() {
        Kanji result = kanjiDAO.findKanjiById(1);

        assertThat(result.getMeanings()).isEqualTo("day, sun, Japan, counter for days");
        assertThat(result.getOnyomiReadings()).containsExactly("ニチ", "ジツ");
        assertThat(result.getKunyomiReadings()).containsExactly("ひ", "-び", "-か");
        assertThat(result)
                .hasFieldOrPropertyWithValue("strokeCount", 4)
                .hasFieldOrPropertyWithValue("strokeOrderSvg", "<svg>...</svg>")
                .hasFieldOrPropertyWithValue("vocab", new String[]{
                        "毎日 【まいにち】every day", "日光 【にっこう】sunlight", "翌日 【よくじつ】next day"});
    }

    @Test
    void testFindKanjiByIdNonExisting() {
        assertThat(kanjiDAO.findKanjiById(999)).isNull();
    }

    @Test
    void testFindKanjiByCharacterExisting() {
        Kanji result = kanjiDAO.findKanjiByCharacter("日");

        assertThat(result).isNotNull();
        assertThat(result.getCharacter()).isEqualTo("日");
        assertThat(result.getGrade()).isEqualTo(1);
    }

    @Test
    void testFindKanjiByCharacterOtherGrade() {
        Kanji result = kanjiDAO.findKanjiByCharacter("人");

        assertThat(result).isNotNull();
        assertThat(result.getGrade()).isEqualTo(2);
        assertThat(result.getMeanings()).isEqualTo("person");
        assertThat(result.getKunyomiReadings()).containsExactly("ひと");
    }

    @Test
    void testFindKanjiByCharacterNonExisting() {
        assertThat(kanjiDAO.findKanjiByCharacter("X")).isNull();
    }

    @Test
    void testFindAllIsOrderedById() {
        List<Kanji> result = kanjiDAO.findAll();

        assertThat(result).extracting(Kanji::getCharacter).containsExactly("日", "月", "人");
    }

    @Test
    void testFindAllGradesAreDistinctAndSorted() {
        List<Integer> result = kanjiDAO.findAllGrades();

        assertThat(result).containsExactly(1, 2);
    }

    @Test
    void testFindAllByGrade() {
        List<Kanji> result = kanjiDAO.findAllByGrade(1);

        assertThat(result).extracting(Kanji::getCharacter).containsExactly("日", "月");
    }

    @Test
    void testFindAllByGradeSingleResult() {
        List<Kanji> result = kanjiDAO.findAllByGrade(2);

        assertThat(result).extracting(Kanji::getCharacter).containsExactly("人");
    }

    @Test
    void testFindAllByGradeNonExisting() {
        assertThat(kanjiDAO.findAllByGrade(99)).isEmpty();
    }
}