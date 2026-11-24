package com.kitsuno.service;

import com.kitsuno.dao.KatakanaDAO;
import com.kitsuno.entity.Katakana;
import com.kitsuno.exception.rest.CharacterNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KatakanaServiceImplTest {

    @Mock
    private KatakanaDAO katakanaDAO;

    @InjectMocks
    private KatakanaServiceImpl katakanaService;

    @Test
    void testFindAll() {
        List<Katakana> katakanaList = List.of(
                new Katakana("ア", "a", "audio-a.mp3", "mnemonic", "story", "stroke-a.svg"),
                new Katakana("イ", "i", "audio-i.mp3", "mnemonic", "story", "stroke-i.svg"));
        when(katakanaDAO.findAll()).thenReturn(katakanaList);

        assertThat(katakanaService.findAll()).isSameAs(katakanaList);
    }

    @Test
    void testFindAllEmpty() {
        when(katakanaDAO.findAll()).thenReturn(List.of());

        assertThat(katakanaService.findAll()).isEmpty();
    }

    @Test
    void testFindByCharacter() {
        Katakana katakana = new Katakana("ア", "a", "audio-a.mp3", "mnemonic", "story", "stroke-a.svg");
        when(katakanaDAO.findByCharacter("a")).thenReturn(katakana);

        assertThat(katakanaService.findByCharacter("a")).isSameAs(katakana);
    }

    @Test
    void testFindByCharacterNotFound() {
        when(katakanaDAO.findByCharacter("x")).thenReturn(null);

        assertThatThrownBy(() -> katakanaService.findByCharacter("x"))
                .isInstanceOf(CharacterNotFoundException.class)
                .hasMessage("Katakana romaji not found: x");
    }
}