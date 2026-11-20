package com.kitsuno.controller;

import com.kitsuno.entity.*;
import com.kitsuno.service.*;
import com.kitsuno.utils.SecurityUtils;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WebController.class)
public class WebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HiraganaService hiraganaService;

    @MockBean
    private KatakanaService katakanaService;

    @MockBean
    private KanjiService kanjiService;

    @MockBean
    private UserService userService;

    @MockBean
    private FlashcardService flashcardService;

    @MockBean
    private GrammarService grammarService;

    @MockBean
    private ApiService apiService;

    private MockedStatic<SecurityUtils> securityUtils;
    private Kanji kanji;

    @BeforeEach
    public void setup() {
        securityUtils = Mockito.mockStatic(SecurityUtils.class);

        kanji = new Kanji("日", 4, 1, "day, sun, Japan, counter for days",
                new String[]{"ニチ", "ジツ"},
                new String[]{"ひ", "-び", "-か"},
                "<svg>...</svg>",
                new String[]{"毎日", "日光"});
    }

    @AfterEach
    public void tearDown() {
        securityUtils.close();
    }

    @Test
    public void testShowWelcome() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("welcome"));
    }

    @Test
    public void testShowAbout() throws Exception {
        mockMvc.perform(get("/about"))
                .andExpect(status().isOk())
                .andExpect(view().name("about"));
    }

    @Test
    public void testShowPrivacyPolicy() throws Exception {
        mockMvc.perform(get("/privacypolicy"))
                .andExpect(status().isOk())
                .andExpect(view().name("privacypolicy"));
    }

    @Test
    public void testShowVocabulary() throws Exception {
        mockMvc.perform(get("/vocabulary").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("vocabulary"));
    }

    @Test
    public void testGetSentenceExamples() throws Exception {
        String query = "tree";

        Map<String, Object> apiResponse = Map.of(
                "sentences", List.of(
                        Map.of(
                                "content", "あの木、大きいね。",
                                "furigana", "あの[木|き]、[大|おお]きいね。",
                                "translation", "That tree is big.",
                                "language", "English",
                                "eng", "That tree is big."
                        )
                )
        );

        when(apiService.getSentenceExamples(query)).thenReturn(apiResponse);

        mockMvc.perform(post("/vocabulary")
                        .param("query", query)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("vocabulary"))
                .andExpect(model().attribute("query", query))
                .andExpect(model().attribute("apiResponse", apiResponse));
    }

    private Hiragana hiraganaWithRomaji(String romaji) {
        Hiragana hiragana = mock(Hiragana.class);
        when(hiragana.getRomaji()).thenReturn(romaji);
        return hiragana;
    }

    private Katakana katakanaWithRomaji(String romaji) {
        Katakana katakana = mock(Katakana.class);
        when(katakana.getRomaji()).thenReturn(romaji);
        return katakana;
    }

    @SuppressWarnings("unchecked")
    private ResultMatcher hasKanaVariants(String modelAttribute, String firstDakutenCharacter) {
        return result -> {
            Map<String, List<Map<String, String>>> variants =
                    (Map<String, List<Map<String, String>>>) Objects.requireNonNull(
                            result.getModelAndView()).getModel().get(modelAttribute);

            assertEquals(List.of("dakuten", "yoon"), new ArrayList<>(variants.keySet()));
            assertEquals(25, variants.get("dakuten").size());
            assertEquals(33, variants.get("yoon").size());
            assertEquals(firstDakutenCharacter, variants.get("dakuten").get(0).get("character"));
            assertEquals("ga", variants.get("dakuten").get(0).get("romaji"));
        };
    }

    @Test
    public void testShowHiragana() throws Exception {
        List<Hiragana> hiraganaList = List.of(
                hiraganaWithRomaji("a"), hiraganaWithRomaji("ya"), hiraganaWithRomaji("wa"));
        when(hiraganaService.findAll()).thenReturn(hiraganaList);

        mockMvc.perform(get("/hiragana"))
                .andExpect(status().isOk())
                .andExpect(view().name("hiragana"))
                .andExpect(model().attribute("hiraganaList", Matchers.hasSize(7)))
                .andExpect(hasKanaVariants("hiraganaVariants", "が"));
    }

    @Test
    public void testShowPracticeHiragana() throws Exception {
        mockMvc.perform(get("/practice-hiragana"))
                .andExpect(status().isOk())
                .andExpect(view().name("hiragana-practice"));
    }

    @Test
    public void testShowKatakana() throws Exception {
        List<Katakana> katakanaList = List.of(
                katakanaWithRomaji("a"), katakanaWithRomaji("yu"), katakanaWithRomaji("wa"));
        when(katakanaService.findAll()).thenReturn(katakanaList);

        mockMvc.perform(get("/katakana"))
                .andExpect(status().isOk())
                .andExpect(view().name("katakana"))
                .andExpect(model().attribute("katakanaList", Matchers.hasSize(7)))
                .andExpect(hasKanaVariants("katakanaVariants", "ガ"));
    }

    @Test
    public void testShowPracticeKatakana() throws Exception {
        mockMvc.perform(get("/practice-katakana"))
                .andExpect(status().isOk())
                .andExpect(view().name("katakana-practice"));
    }

    @Test
    public void testShowKanji() throws Exception {
        Map<Integer, List<Kanji>> kanjiMap = Map.of(1, List.of(new Kanji()));

        when(kanjiService.findAllGroupedByGrade()).thenReturn(kanjiMap);

        mockMvc.perform(get("/kanji"))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji"))
                .andExpect(model().attribute("kanjiMap", kanjiMap));
    }

    @Test
    public void testShowKanjiDetailsAuthenticatedUserWithFlashcard() throws Exception {
        User user = new User();
        user.setId(7);

        when(kanjiService.findKanjiByCharacter("日")).thenReturn(kanji);
        securityUtils.when(() -> SecurityUtils.getAuthenticatedUser(userService))
                .thenReturn(Optional.of(user));
        when(flashcardService.getFlashcardByUserAndKanji(7, "日")).thenReturn(new Flashcard());

        mockMvc.perform(get("/kanji/{character}", "日"))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji-details"))
                .andExpect(model().attribute("kanji", kanji))
                .andExpect(model().attributeExists("flashcardDTO"))
                .andExpect(model().attribute("userId", 7))
                .andExpect(model().attribute("hasFlashcard", true));
    }

    @Test
    public void testShowKanjiDetailsAuthenticatedUserWithoutFlashcard() throws Exception {
        User user = new User();
        user.setId(7);

        when(kanjiService.findKanjiByCharacter("日")).thenReturn(kanji);
        securityUtils.when(() -> SecurityUtils.getAuthenticatedUser(userService))
                .thenReturn(Optional.of(user));
        when(flashcardService.getFlashcardByUserAndKanji(7, "日")).thenReturn(null);

        mockMvc.perform(get("/kanji/{character}", "日"))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji-details"))
                .andExpect(model().attribute("kanji", kanji))
                .andExpect(model().attributeExists("flashcardDTO"))
                .andExpect(model().attribute("userId", 7))
                .andExpect(model().attribute("hasFlashcard", false));
    }

    @Test
    public void testShowKanjiDetailsUnauthenticatedUser() throws Exception {
        when(kanjiService.findKanjiByCharacter("日")).thenReturn(kanji);
        securityUtils.when(() -> SecurityUtils.getAuthenticatedUser(userService))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/kanji/{character}", "日"))
                .andExpect(status().isOk())
                .andExpect(view().name("kanji-details"))
                .andExpect(model().attribute("kanji", kanji))
                .andExpect(model().attributeExists("flashcardDTO"))
                .andExpect(model().attributeDoesNotExist("userId"))
                .andExpect(model().attribute("hasFlashcard", false));

        verifyNoInteractions(flashcardService);
    }

    @Test
    public void testShowGrammar() throws Exception {
        List<Grammar> grammarList = List.of(new Grammar(), new Grammar(), new Grammar());
        when(grammarService.findAll()).thenReturn(grammarList);

        mockMvc.perform(get("/grammar"))
                .andExpect(status().isOk())
                .andExpect(view().name("grammar"))
                .andExpect(model().attribute("grammarList", grammarList));
    }

    @Test
    public void testShowLesson() throws Exception {
        Grammar prevLesson = new Grammar();
        Grammar lesson = new Grammar();
        Grammar nextLesson = new Grammar();

        when(grammarService.findPrevious(2)).thenReturn(prevLesson);
        when(grammarService.findById(2)).thenReturn(lesson);
        when(grammarService.findNext(2)).thenReturn(nextLesson);

        mockMvc.perform(get("/grammar/{id}", 2))
                .andExpect(status().isOk())
                .andExpect(view().name("grammar-lesson"))
                .andExpect(model().attribute("prevLesson", prevLesson))
                .andExpect(model().attribute("lesson", lesson))
                .andExpect(model().attribute("nextLesson", nextLesson));
    }

    @Test
    public void testShowLessonInvalidId() throws Exception {
        mockMvc.perform(get("/grammar/{id}", "abc"))
                .andExpect(status().isBadRequest());
    }
}