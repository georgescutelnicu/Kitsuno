package com.kitsuno.controller;

import com.kitsuno.dto.FlashcardDTO;
import com.kitsuno.entity.Flashcard;
import com.kitsuno.entity.Kanji;
import com.kitsuno.entity.User;
import com.kitsuno.service.FlashcardService;
import com.kitsuno.service.KanjiService;
import com.kitsuno.service.UserService;
import com.kitsuno.utils.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FlashcardController.class)
public class FlashcardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlashcardService flashcardService;

    @MockBean
    private KanjiService kanjiService;

    @MockBean
    private UserService userService;

    private MockedStatic<SecurityUtils> securityUtils;

    private Kanji kanji1;
    private User user1;
    private Flashcard flashcard1;

    private static boolean python3Available() {
        try {
            Process process = new ProcessBuilder("python3", "--version").redirectErrorStream(true).start();
            process.getInputStream().readAllBytes();
            return process.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    @BeforeEach
    public void setup() {
        securityUtils = Mockito.mockStatic(SecurityUtils.class);

        kanji1 = new Kanji("日", 4, 1, "day, sun, Japan, counter for days",
                new String[]{"ニチ", "ジツ"},
                new String[]{"ひ", "-び", "-か"},
                "<svg>...</svg>",
                new String[]{"毎日", "日光"});

        user1 = new User("user1", "user1@example.com", "hashedpassword1", true);

        flashcard1 = new Flashcard(new String[]{"ひあさ morning sun"}, "Flashcard note for 日", kanji1, user1);
        flashcard1.setId(1);
    }

    @AfterEach
    public void tearDown() {
        securityUtils.close();
    }

    private void loginAs(User user) {
        securityUtils.when(() -> SecurityUtils.getAuthenticatedUser(userService))
                .thenReturn(Optional.of(user));
    }

    private void loggedOut() {
        securityUtils.when(() -> SecurityUtils.getAuthenticatedUser(userService))
                .thenReturn(Optional.empty());
    }

    @Test
    public void testSaveOrUpdateFlashcardSuccess() throws Exception {
        FlashcardDTO flashcardDTO = new FlashcardDTO();
        flashcardDTO.setVocabWord1("word1");
        flashcardDTO.setVocabMeaning1("meaning1");
        flashcardDTO.setVocabWord2("word2");
        flashcardDTO.setVocabMeaning2("meaning2");
        flashcardDTO.setKanjiId(0);

        String kanjiCharacter = "日";
        int userId = 1;

        mockMvc.perform(post("/kanji/{character}", kanjiCharacter)
                        .with(csrf())
                        .flashAttr("flashcardDTO", flashcardDTO)
                        .param("kanjiCharacter", kanjiCharacter)
                        .param("userId", String.valueOf(userId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/flashcards"));

        verify(flashcardService, times(1)).saveOrUpdateFlashcard(flashcardDTO, userId, kanjiCharacter);
    }

    @Test
    public void testSaveOrUpdateFlashcardValidationFailure() throws Exception {
        FlashcardDTO flashcardDTO = new FlashcardDTO();

        String kanjiCharacter = "日";
        int userId = 1;

        when(kanjiService.findKanjiByCharacter(kanjiCharacter)).thenReturn(kanji1);

        mockMvc.perform(post("/kanji/{character}", kanjiCharacter)
                        .with(csrf())
                        .flashAttr("flashcardDTO", flashcardDTO)
                        .param("kanjiCharacter", kanjiCharacter)
                        .param("userId", String.valueOf(userId)))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji-details"))
                .andExpect(model().attribute("hasError", true))
                .andExpect(model().attribute("userId", userId))
                .andExpect(model().attribute("kanji", kanji1))
                .andExpect(model().attribute("flashcardDTO", flashcardDTO))
                .andExpect(model().attribute("hasFlashcard", false));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    public void testSaveOrUpdateFlashcardVocabWordTooLong() throws Exception {
        FlashcardDTO flashcardDTO = new FlashcardDTO();
        flashcardDTO.setVocabWord1("123456789");
        flashcardDTO.setVocabMeaning1("meaning1");
        flashcardDTO.setKanjiId(1);

        when(kanjiService.findKanjiByCharacter("日")).thenReturn(kanji1);

        mockMvc.perform(post("/kanji/{character}", "日")
                        .with(csrf())
                        .flashAttr("flashcardDTO", flashcardDTO)
                        .param("kanjiCharacter", "日")
                        .param("userId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji-details"))
                .andExpect(model().attributeHasFieldErrors("flashcardDTO", "vocabWord1"));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    public void testSaveOrUpdateFlashcardMeaningWithoutWordIsNotAPair() throws Exception {
        FlashcardDTO flashcardDTO = new FlashcardDTO();
        flashcardDTO.setVocabMeaning1("meaning1");
        flashcardDTO.setKanjiId(1);

        when(kanjiService.findKanjiByCharacter("日")).thenReturn(kanji1);

        mockMvc.perform(post("/kanji/{character}", "日")
                        .with(csrf())
                        .flashAttr("flashcardDTO", flashcardDTO)
                        .param("kanjiCharacter", "日")
                        .param("userId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji-details"))
                .andExpect(model().attribute("hasError", true));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    public void testSaveOrUpdateFlashcardValidationFailureWhenFlashcardAlreadyExists() throws Exception {
        String kanjiCharacter = "日";
        int userId = 1;

        when(kanjiService.findKanjiByCharacter(kanjiCharacter)).thenReturn(kanji1);
        when(flashcardService.getFlashcardByUserAndKanji(userId, kanjiCharacter)).thenReturn(flashcard1);

        mockMvc.perform(post("/kanji/{character}", kanjiCharacter)
                        .with(csrf())
                        .flashAttr("flashcardDTO", new FlashcardDTO())
                        .param("kanjiCharacter", kanjiCharacter)
                        .param("userId", String.valueOf(userId)))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji-details"))
                .andExpect(model().attribute("hasFlashcard", true));

        verify(flashcardService, never()).saveOrUpdateFlashcard(any(), anyInt(), any());
    }

    @Test
    public void testShowFlashcardsAuthenticated() throws Exception {
        loginAs(user1);

        List<Flashcard> flashcardsList = List.of(flashcard1);
        when(flashcardService.getAllFlashcardsByUserId(user1.getId())).thenReturn(flashcardsList);

        mockMvc.perform(get("/flashcards").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("flashcard"))
                .andExpect(model().attribute("flashcardsList", flashcardsList));
    }

    @Test
    public void testShowFlashcardsUnauthenticated() throws Exception {
        loggedOut();

        mockMvc.perform(get("/flashcards").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("flashcard"))
                .andExpect(model().attributeDoesNotExist("flashcardsList"));

        verifyNoInteractions(flashcardService);
    }

    @Test
    public void testExportCsv() throws Exception {
        loginAs(user1);
        when(flashcardService.getAllFlashcardsByUserId(user1.getId())).thenReturn(List.of(flashcard1));

        MvcResult result = mockMvc.perform(post("/flashcards/export_flashcards_csv").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(header().string("Content-Disposition", "attachment; filename=user1_flashcards.csv"))
                .andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertTrue(body.startsWith("\uFEFFKanji,Kunyomi,Onyomi,Meaning,Notes,Vocabulary"),
                "CSV should start with a BOM followed by the header row");
        assertTrue(body.contains("\"日\",\"ひ, -び, -か\",\"ニチ, ジツ\","
                        + "\"day, sun, Japan, counter for days\",\"Flashcard note for 日\",\"ひあさ morning sun\""),
                "CSV should contain the flashcard row");
    }

    @Test
    public void testExportCsvUnauthenticated() throws Exception {
        loggedOut();

        MvcResult result = mockMvc.perform(post("/flashcards/export_flashcards_csv").with(csrf()))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        verifyNoInteractions(flashcardService);
    }

    @Test
    public void testExportJson() throws Exception {
        loginAs(user1);
        when(flashcardService.getAllFlashcardsByUserId(user1.getId())).thenReturn(List.of(flashcard1));

        mockMvc.perform(post("/flashcards/export_flashcards_json").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/json")))
                .andExpect(header().string("Content-Disposition", "attachment; filename=user1_flashcards.json"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].kanji").value("日"))
                .andExpect(jsonPath("$[0].kunyomi").value("ひ, -び, -か"))
                .andExpect(jsonPath("$[0].onyomi").value("ニチ, ジツ"))
                .andExpect(jsonPath("$[0].meaning").value("day, sun, Japan, counter for days"))
                .andExpect(jsonPath("$[0].notes").value("Flashcard note for 日"))
                .andExpect(jsonPath("$[0].vocabulary").value("ひあさ morning sun"));
    }

    @Test
    public void testExportJsonUnauthenticated() throws Exception {
        loggedOut();

        MvcResult result = mockMvc.perform(post("/flashcards/export_flashcards_json").with(csrf()))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        verifyNoInteractions(flashcardService);
    }

    @Test
    public void testExportAnki() throws Exception {
        Assumptions.assumeTrue(python3Available(), "python3 is not available");

        loginAs(user1);
        when(flashcardService.getAllFlashcardsByUserId(user1.getId())).thenReturn(List.of(flashcard1));

        MvcResult result = mockMvc.perform(post("/flashcards/export_flashcards_anki").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/octet-stream")))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"user1_flashcards.apkg\""))
                .andReturn();

        byte[] body = result.getResponse().getContentAsByteArray();

        // an .apkg is a zip archive, so it must start with the "PK" magic bytes;
        assertTrue(body.length > 2 && body[0] == 'P' && body[1] == 'K',
                "Expected a zip archive but got: " + new String(body, StandardCharsets.UTF_8));
    }

    @Test
    public void testExportAnkiUnauthenticated() throws Exception {
        loggedOut();

        MvcResult result = mockMvc.perform(post("/flashcards/export_flashcards_anki").with(csrf()))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("", result.getResponse().getContentAsString());
        verifyNoInteractions(flashcardService);
    }

    @Test
    public void testDeleteFlashcard() throws Exception {
        mockMvc.perform(post("/flashcards/delete/{id}", flashcard1.getId())
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/flashcards"));

        verify(flashcardService, times(1)).deleteFlashcard(flashcard1.getId());
    }
}