package com.kitsuno.rest;

import com.kitsuno.entity.Hiragana;
import com.kitsuno.entity.Kanji;
import com.kitsuno.entity.Katakana;
import com.kitsuno.exception.rest.CharacterNotFoundException;
import com.kitsuno.service.HiraganaService;
import com.kitsuno.service.KanjiService;
import com.kitsuno.service.KatakanaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CharacterRestController.class)
class CharacterRestControllerTest {

    private static final String API_KEY_HEADER = "API-KEY";
    private static final String API_KEY = "mock-api-key";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HiraganaService hiraganaService;

    @MockBean
    private KatakanaService katakanaService;

    @MockBean
    private KanjiService kanjiService;

    private Hiragana hiragana1;
    private Hiragana hiragana2;
    private Katakana katakana1;
    private Katakana katakana2;
    private Kanji kanji1;
    private Kanji kanji2;

    @BeforeEach
    void setup() {
        hiragana1 = new Hiragana("あ", "a", "audio_a.mp3", "mnemonic_a", "story_a",
                "stroke_order_a.png");
        hiragana2 = new Hiragana("い", "i", "audio_i.mp3", "mnemonic_i", "story_i",
                "stroke_order_i.png");

        katakana1 = new Katakana("ア", "a", "audio_a.mp3", "mnemonic_a", "story_a",
                "stroke_order_a.png");
        katakana2 = new Katakana("イ", "i", "audio_i.mp3", "mnemonic_i", "story_i",
                "stroke_order_i.png");

        kanji1 = new Kanji(
                "日",
                4,
                1,
                "day, sun, Japan, counter for days",
                new String[]{"ニチ", "ジツ"},
                new String[]{"ひ", "-び", "-か"},
                "<svg>...</svg>",
                new String[]{"毎日 【まいにち】every day", "日光 【にっこう】sunlight", "翌日 【よくじつ】next day"}
        );

        kanji2 = new Kanji(
                "人",
                2,
                1,
                "person",
                new String[]{"ジン", "ニン"},
                new String[]{"ひと"},
                "<svg>...</svg>",
                new String[]{"~人 【じん】 often used for citizenship after a country", "友人 【ゆうじん】friend"}
        );
    }

    @Test
    void testGetAllHiragana() throws Exception {
        when(hiraganaService.findAll()).thenReturn(Arrays.asList(hiragana1, hiragana2));

        mockMvc.perform(get("/api/hiragana").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].character").value("あ"))
                .andExpect(jsonPath("$[0].romaji").value("a"))
                .andExpect(jsonPath("$[1].character").value("い"))
                .andExpect(jsonPath("$[1].romaji").value("i"));
    }

    @Test
    void testGetHiraganaByRomaji() throws Exception {
        when(hiraganaService.findByCharacter("a")).thenReturn(hiragana1);

        mockMvc.perform(get("/api/hiragana/a").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.character").value("あ"))
                .andExpect(jsonPath("$.romaji").value("a"));

        verify(hiraganaService, times(1)).findByCharacter("a");
    }

    @Test
    void testGetHiraganaMissingApiKey() throws Exception {
        mockMvc.perform(get("/api/hiragana"))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(hiraganaService);
    }

    @Test
    void testGetAllKatakana() throws Exception {
        when(katakanaService.findAll()).thenReturn(Arrays.asList(katakana1, katakana2));

        mockMvc.perform(get("/api/katakana").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].character").value("ア"))
                .andExpect(jsonPath("$[0].romaji").value("a"))
                .andExpect(jsonPath("$[1].character").value("イ"))
                .andExpect(jsonPath("$[1].romaji").value("i"));
    }

    @Test
    void testGetKatakanaByRomaji() throws Exception {
        when(katakanaService.findByCharacter("a")).thenReturn(katakana1);

        mockMvc.perform(get("/api/katakana/a").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.character").value("ア"))
                .andExpect(jsonPath("$.romaji").value("a"));

        verify(katakanaService, times(1)).findByCharacter("a");
    }

    @Test
    void testGetKatakanaMissingApiKey() throws Exception {
        mockMvc.perform(get("/api/katakana/a"))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(katakanaService);
    }

    @Test
    void testGetAllKanji() throws Exception {
        when(kanjiService.findAll()).thenReturn(Arrays.asList(kanji1, kanji2));

        mockMvc.perform(get("/api/kanji").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].character").value("日"))
                .andExpect(jsonPath("$[1].character").value("人"));
    }

    @Test
    void testGetKanjiById() throws Exception {
        when(kanjiService.findKanjiById(1)).thenReturn(kanji1);

        mockMvc.perform(get("/api/kanji/1").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.character").value("日"))
                .andExpect(jsonPath("$.grade").value(1))
                .andExpect(jsonPath("$.meanings").value("day, sun, Japan, counter for days"))
                .andExpect(jsonPath("$.onyomiReadings[0]").value("ニチ"))
                .andExpect(jsonPath("$.kunyomiReadings.length()").value(3))
                .andExpect(jsonPath("$.vocab").isArray())
                .andExpect(jsonPath("$.vocab.length()").value(3))
                .andExpect(jsonPath("$.vocab[0]").value("毎日 【まいにち】every day"));

        verify(kanjiService, times(1)).findKanjiById(1);
    }

    @Test
    void testGetKanjiByIdNotANumber() throws Exception {
        mockMvc.perform(get("/api/kanji/abc").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid input for parameter: id"))
                .andExpect(jsonPath("$.details").value("The provided value is not of the expected type: int"));

        verifyNoInteractions(kanjiService);
    }

    @Test
    void testGetHiraganaNotFound() throws Exception {
        when(hiraganaService.findByCharacter("zzz"))
                .thenThrow(new CharacterNotFoundException("Hiragana character zzz was not found"));

        mockMvc.perform(get("/api/hiragana/zzz").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Hiragana character zzz was not found"))
                .andExpect(jsonPath("$.details").value("The specified character could not be found in the database"))
                .andExpect(jsonPath("$.timeStamp").exists());
    }

    @Test
    void testGetKatakanaNotFound() throws Exception {
        when(katakanaService.findByCharacter("zzz"))
                .thenThrow(new CharacterNotFoundException("Katakana character zzz was not found"));

        mockMvc.perform(get("/api/katakana/zzz").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Katakana character zzz was not found"))
                .andExpect(jsonPath("$.details").value("The specified character could not be found in the database"));
    }

    @Test
    void testGetKanjiNotFound() throws Exception {
        when(kanjiService.findKanjiById(9999))
                .thenThrow(new CharacterNotFoundException("Kanji with id 9999 was not found"));

        mockMvc.perform(get("/api/kanji/9999").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Kanji with id 9999 was not found"))
                .andExpect(jsonPath("$.details").value("The specified character could not be found in the database"));
    }

    @Test
    void testGetKanjiMissingApiKey() throws Exception {
        mockMvc.perform(get("/api/kanji/1"))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(kanjiService);
    }
}