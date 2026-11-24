package com.kitsuno.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kitsuno.dto.FlashcardDTO;
import com.kitsuno.entity.Flashcard;
import com.kitsuno.entity.Kanji;
import com.kitsuno.entity.User;
import com.kitsuno.exception.rest.FlashcardNotFoundException;
import com.kitsuno.service.FlashcardService;
import com.kitsuno.service.KanjiService;
import com.kitsuno.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FlashcardRestController.class)
class FlashcardRestControllerTest {

    private static final String API_KEY_HEADER = "API-KEY";
    private static final String API_KEY = "mock-api-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FlashcardService flashcardService;

    @MockBean
    private UserService userService;

    @MockBean
    private KanjiService kanjiService;

    private User user1;
    private Kanji kanji1;
    private Kanji kanji2;
    private Flashcard flashcard1;
    private Flashcard flashcard2;

    @BeforeEach
    void setup() {
        user1 = new User("user1", "user1@example.com", "hashedpassword1", true);
        user1.setId(1);
        user1.setApiKey(API_KEY);
        when(userService.findByApiKey(API_KEY)).thenReturn(Optional.of(user1));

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
        kanji1.setId(1);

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
        kanji2.setId(2);

        flashcard1 = new Flashcard(new String[]{"ひあさ morning sun"}, "Flashcard note for 日", kanji1, user1);
        flashcard1.setId(1);
        flashcard2 = new Flashcard(new String[]{"ひとびと people"}, "Flashcard note for 人", kanji2, user1);
        flashcard2.setId(2);
    }

    private FlashcardDTO validFlashcardDTO() {
        FlashcardDTO dto = new FlashcardDTO();
        dto.setVocabWord1("ひあさ");
        dto.setVocabMeaning1("morning sun");
        dto.setVocabWord2("あさ");
        dto.setVocabMeaning2("morning");
        dto.setNotes("Flashcard note for 日");
        dto.setKanjiId(1);
        return dto;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

 
    @Test
    void testGetAllFlashcardsForUser() throws Exception {
        when(flashcardService.getAllFlashcardsByUserId(1)).thenReturn(Arrays.asList(flashcard1, flashcard2));

        mockMvc.perform(get("/api/flashcards").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].kanjiCharacter").value("日"))
                .andExpect(jsonPath("$[0].kanjiGrade").value(1))
                .andExpect(jsonPath("$[0].kanjiMeanings").value("day, sun, Japan, counter for days"))
                .andExpect(jsonPath("$[0].onyomiReadings[0]").value("ニチ"))
                .andExpect(jsonPath("$[0].kunyomiReadings[0]").value("ひ"))
                .andExpect(jsonPath("$[0].vocabulary[0]").value("ひあさ morning sun"))
                .andExpect(jsonPath("$[0].notes").value("Flashcard note for 日"))
                .andExpect(jsonPath("$[1].kanjiCharacter").value("人"));
    }

    @Test
    void testGetAllFlashcardsForUserEmpty() throws Exception {
        when(flashcardService.getAllFlashcardsByUserId(1)).thenReturn(List.of());

        mockMvc.perform(get("/api/flashcards").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void testGetAllFlashcardsMissingApiKey() throws Exception {
        mockMvc.perform(get("/api/flashcards"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Resource not found"));

        verifyNoInteractions(flashcardService);
    }

    @Test
    void testGetFlashcardByUserAndId() throws Exception {
        when(flashcardService.getFlashcardByUserAndId(1, 2)).thenReturn(flashcard2);

        mockMvc.perform(get("/api/flashcards/2").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.kanjiCharacter").value("人"))
                .andExpect(jsonPath("$.notes").value("Flashcard note for 人"));
    }

    @Test
    void testGetFlashcardByUserAndIdNotFound() throws Exception {
        when(flashcardService.getFlashcardByUserAndId(1, 999)).thenThrow(
                new FlashcardNotFoundException("Flashcard with id 999 was not found for the current user"));

        mockMvc.perform(get("/api/flashcards/999").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Flashcard with id 999 was not found for the current user"))
                .andExpect(jsonPath("$.details").value("The specified flashcard could not be found in the database"))
                .andExpect(jsonPath("$.timeStamp").exists());
    }

    @Test
    void testGetFlashcardByIdNotANumber() throws Exception {
        mockMvc.perform(get("/api/flashcards/abc").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid input for parameter: flashcardId"))
                .andExpect(jsonPath("$.details").value("The provided value is not of the expected type: int"));

        verifyNoInteractions(flashcardService);
    }

    @Test
    void testCreateFlashcard() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        dto.setUserId(99);
        when(kanjiService.findKanjiById(1)).thenReturn(kanji1);

        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isCreated())
                .andExpect(content().string(""));

        ArgumentCaptor<FlashcardDTO> captor = ArgumentCaptor.forClass(FlashcardDTO.class);
        verify(flashcardService, times(1)).saveOrUpdateFlashcard(captor.capture(), eq(1), eq("日"));

        FlashcardDTO saved = captor.getValue();
        assertEquals(Integer.valueOf(1), saved.getUserId());
        assertEquals(Integer.valueOf(1), saved.getKanjiId());
        assertEquals("Flashcard note for 日", saved.getNotes());
        assertArrayEquals(new String[]{"ひあさ morning sun", "あさ morning"}, saved.getVocabularyAsArray());
    }

    @Test
    void testCreateFlashcardAlreadyExists() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        when(kanjiService.findKanjiById(1)).thenReturn(kanji1);
        when(flashcardService.getFlashcardByUserAndKanji(1, "日")).thenReturn(new Flashcard());

        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Flashcard with kanji character 日 already exists " +
                        "for the current user. Try to update it instead."))
                .andExpect(jsonPath("$.details").value("The flashcard already exists"));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    void testCreateFlashcardWithoutVocabPair() throws Exception {
        FlashcardDTO noVocab = new FlashcardDTO();
        noVocab.setKanjiId(1);
        when(kanjiService.findKanjiById(1)).thenReturn(kanji1);

        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(noVocab)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Flashcard must have at least one vocabulary word and meaning pair."))
                .andExpect(jsonPath("$.details").value("Please provide a valid vocabulary pair"));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    void testCreateFlashcardVocabWordTooLong() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        dto.setVocabWord1("123456789");

        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details")
                        .value(containsString("vocabWord1: Vocabulary word must not exceed 8 characters")));

        verifyNoInteractions(flashcardService);
    }

    @Test
    void testCreateFlashcardNotesTooLong() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        dto.setNotes("n".repeat(201));

        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details")
                        .value(containsString("notes: Notes must not exceed 200 characters")));

        verifyNoInteractions(flashcardService);
    }

    @Test
    void testCreateFlashcardMissingKanjiId() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        dto.setKanjiId(null);

        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details").value(containsString("kanjiId")));

        verifyNoInteractions(flashcardService);
    }

    @Test
    void testCreateFlashcardKanjiNotFoundThrowsException() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        dto.setKanjiId(999);
        when(kanjiService.findKanjiById(999)).thenThrow(new NullPointerException("Kanji not found"));

        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isOk())
                .andExpect(view().name("error"));

        verifyNoInteractions(flashcardService);
    }

    @Test
    void testCreateFlashcardMalformedJson() throws Exception {
        mockMvc.perform(post("/api/flashcards")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request body"))
                .andExpect(jsonPath("$.details").value("Request contains unknown fields or malformed JSON"));

        verifyNoInteractions(flashcardService);
    }

    @Test
    void testUpdateFlashcard() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        dto.setNotes("Updated Flashcard note for 日");
        dto.setKanjiId(2);
        dto.setUserId(99);

        when(flashcardService.getFlashcardByUserAndId(1, 1)).thenReturn(flashcard1);
        when(kanjiService.findKanjiById(1)).thenReturn(kanji1);

        mockMvc.perform(put("/api/flashcards/{flashcardId}", 1)
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isOk());

        ArgumentCaptor<FlashcardDTO> captor = ArgumentCaptor.forClass(FlashcardDTO.class);
        verify(flashcardService, times(1)).saveOrUpdateFlashcard(captor.capture(), eq(1), eq("日"));

        FlashcardDTO saved = captor.getValue();
        assertEquals(Integer.valueOf(1), saved.getUserId());
        assertEquals(Integer.valueOf(1), saved.getKanjiId());
        assertEquals("Updated Flashcard note for 日", saved.getNotes());
    }

    @Test
    void testUpdateFlashcardNotFound() throws Exception {
        FlashcardDTO dto = validFlashcardDTO();
        when(flashcardService.getFlashcardByUserAndId(1, 999)).thenReturn(null);

        mockMvc.perform(put("/api/flashcards/{flashcardId}", 999)
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Flashcard with id 999 was not found for the current user."))
                .andExpect(jsonPath("$.details").value("The specified flashcard could not be found in the database"));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    void testUpdateFlashcardWithoutVocabPair() throws Exception {
        FlashcardDTO noVocab = new FlashcardDTO();
        noVocab.setKanjiId(1);
        when(flashcardService.getFlashcardByUserAndId(1, 1)).thenReturn(flashcard1);

        mockMvc.perform(put("/api/flashcards/{flashcardId}", 1)
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(noVocab)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Flashcard must have at least one vocabulary word and meaning pair."));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    void testDeleteFlashcard() throws Exception {
        when(flashcardService.getFlashcardByUserAndId(1, 1)).thenReturn(flashcard1);

        mockMvc.perform(delete("/api/flashcards/1")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk());

        verify(flashcardService, times(1)).deleteFlashcard(1);
    }

    @Test
    void testDeleteFlashcardNotFound() throws Exception {
        when(flashcardService.getFlashcardByUserAndId(1, 999)).thenThrow(
                new FlashcardNotFoundException("Flashcard with id 999 was not found for the current user"));

        mockMvc.perform(delete("/api/flashcards/999")
                        .with(csrf())
                        .header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.details").value("The specified flashcard could not be found in the database"));

        verify(flashcardService, never()).deleteFlashcard(anyInt());
    }
}