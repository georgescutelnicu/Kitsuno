package com.kitsuno.service;

import com.kitsuno.dao.HiraganaDAO;
import com.kitsuno.entity.Hiragana;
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
class HiraganaServiceImplTest {

    @Mock
    private HiraganaDAO hiraganaDAO;

    @InjectMocks
    private HiraganaServiceImpl hiraganaService;

    @Test
    void testFindAll() {
        List<Hiragana> hiraganaList = List.of(
                new Hiragana("あ", "a", "audio-a.mp3", "mnemonic", "story", "stroke-a.svg"),
                new Hiragana("い", "i", "audio-i.mp3", "mnemonic", "story", "stroke-i.svg"));
        when(hiraganaDAO.findAll()).thenReturn(hiraganaList);

        assertThat(hiraganaService.findAll()).isSameAs(hiraganaList);
    }

    @Test
    void testFindAllEmpty() {
        when(hiraganaDAO.findAll()).thenReturn(List.of());

        assertThat(hiraganaService.findAll()).isEmpty();
    }

    @Test
    void testFindByCharacter() {
        Hiragana hiragana = new Hiragana("あ", "a", "audio-a.mp3", "mnemonic", "story", "stroke-a.svg");
        when(hiraganaDAO.findByCharacter("a")).thenReturn(hiragana);

        assertThat(hiraganaService.findByCharacter("a")).isSameAs(hiragana);
    }

    @Test
    void testFindByCharacterNotFound() {
        when(hiraganaDAO.findByCharacter("x")).thenReturn(null);

        assertThatThrownBy(() -> hiraganaService.findByCharacter("x"))
                .isInstanceOf(CharacterNotFoundException.class)
                .hasMessage("Hiragana romaji not found: x");
    }
}