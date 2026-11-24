package com.kitsuno.dao;

import com.kitsuno.entity.Katakana;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ComponentScan(basePackages = "com.kitsuno.dao")
@Sql(scripts = "/katakana_data.sql")
class KatakanaDAOImplTest {

    @Autowired
    private KatakanaDAO katakanaDAO;

    @Test
    void testFindAll() {
        List<Katakana> result = katakanaDAO.findAll();

        assertThat(result).extracting(Katakana::getRomaji).containsExactlyInAnyOrder("a", "i");
        assertThat(result).extracting(Katakana::getCharacter).containsExactlyInAnyOrder("ア", "イ");
    }

    @Test
    void testFindByCharacterExisting() {
        Katakana result = katakanaDAO.findByCharacter("a");

        assertThat(result).isNotNull();
        assertThat(result.getCharacter()).isEqualTo("ア");
        assertThat(result.getRomaji()).isEqualTo("a");
    }

    @Test
    void testFindByCharacterSecondRow() {
        Katakana result = katakanaDAO.findByCharacter("i");

        assertThat(result).isNotNull();
        assertThat(result.getCharacter()).isEqualTo("イ");
    }

    @Test
    void testFindByCharacterMapsAllColumns() {
        assertThat(katakanaDAO.findByCharacter("a"))
                .hasFieldOrPropertyWithValue("character", "ア")
                .hasFieldOrPropertyWithValue("romaji", "a")
                .hasFieldOrPropertyWithValue("audio", "audio-a.mp3")
                .hasFieldOrPropertyWithValue("mnemonic", "Looks angular like A")
                .hasFieldOrPropertyWithValue("story", "A story for Katakana A")
                .hasFieldOrPropertyWithValue("strokeOrder", "stroke-a.svg");
    }

    @Test
    void testFindByCharacterNonExisting() {
        assertThat(katakanaDAO.findByCharacter("x")).isNull();
    }

    @Test
    void testFindByCharacterDoesNotMatchTheKanaItself() {
        assertThat(katakanaDAO.findByCharacter("ア")).isNull();
    }
}