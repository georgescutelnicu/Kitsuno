package com.kitsuno.dao;

import com.kitsuno.entity.Hiragana;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ComponentScan(basePackages = "com.kitsuno.dao")
@Sql(scripts = "/hiragana_data.sql")
class HiraganaDAOImplTest {

    @Autowired
    private HiraganaDAO hiraganaDAO;

    @Test
    void testFindAll() {
        List<Hiragana> result = hiraganaDAO.findAll();

        assertThat(result).extracting(Hiragana::getRomaji).containsExactlyInAnyOrder("a", "i");
        assertThat(result).extracting(Hiragana::getCharacter).containsExactlyInAnyOrder("あ", "い");
    }

    @Test
    void testFindByCharacterExisting() {
        Hiragana result = hiraganaDAO.findByCharacter("a");

        assertThat(result).isNotNull();
        assertThat(result.getCharacter()).isEqualTo("あ");
        assertThat(result.getRomaji()).isEqualTo("a");
    }

    @Test
    void testFindByCharacterSecondRow() {
        Hiragana result = hiraganaDAO.findByCharacter("i");

        assertThat(result).isNotNull();
        assertThat(result.getCharacter()).isEqualTo("い");
    }

    @Test
    void testFindByCharacterMapsAllColumns() {
        assertThat(hiraganaDAO.findByCharacter("a"))
                .hasFieldOrPropertyWithValue("character", "あ")
                .hasFieldOrPropertyWithValue("romaji", "a")
                .hasFieldOrPropertyWithValue("audio", "audio-a.mp3")
                .hasFieldOrPropertyWithValue("mnemonic", "Looks like a person bowing")
                .hasFieldOrPropertyWithValue("story", "A story for A")
                .hasFieldOrPropertyWithValue("strokeOrder", "stroke-a.svg");
    }

    @Test
    void testFindByCharacterNonExisting() {
        assertThat(hiraganaDAO.findByCharacter("x")).isNull();
    }

    @Test
    void testFindByCharacterDoesNotMatchTheKanaItself() {
        assertThat(hiraganaDAO.findByCharacter("あ")).isNull();
    }
}