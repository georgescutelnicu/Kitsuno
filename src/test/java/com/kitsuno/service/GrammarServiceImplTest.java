package com.kitsuno.service;

import com.kitsuno.dao.GrammarDAO;
import com.kitsuno.entity.Grammar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrammarServiceImplTest {

    @Mock
    private GrammarDAO grammarDAO;

    @InjectMocks
    private GrammarServiceImpl grammarService;

    @Test
    void testFindAll() {
        List<Grammar> lessons = List.of(new Grammar("State of being", "<p>One</p>"),
                new Grammar("Negative verbs", "<p>Two</p>"));
        when(grammarDAO.findAll()).thenReturn(lessons);

        assertThat(grammarService.findAll()).isSameAs(lessons);
    }

    @Test
    void testFindById() {
        Grammar lesson = new Grammar("Te form", "<p>Three</p>");
        when(grammarDAO.findById(3)).thenReturn(lesson);

        assertThat(grammarService.findById(3)).isSameAs(lesson);
    }

    @Test
    void testFindByIdNonExistingReturnsNull() {
        when(grammarDAO.findById(999)).thenReturn(null);

        assertThat(grammarService.findById(999)).isNull();
    }

    @Test
    void testFindPrevious() {
        Grammar previous = new Grammar("State of being", "<p>One</p>");
        when(grammarDAO.findPrevious(2)).thenReturn(previous);

        assertThat(grammarService.findPrevious(2)).isSameAs(previous);
    }

    @Test
    void testFindPreviousOfFirstLessonReturnsNull() {
        when(grammarDAO.findPrevious(1)).thenReturn(null);

        assertThat(grammarService.findPrevious(1)).isNull();
    }

    @Test
    void testFindNext() {
        Grammar next = new Grammar("Te form", "<p>Three</p>");
        when(grammarDAO.findNext(2)).thenReturn(next);

        assertThat(grammarService.findNext(2)).isSameAs(next);
    }

    @Test
    void testFindNextOfLastLessonReturnsNull() {
        when(grammarDAO.findNext(3)).thenReturn(null);

        assertThat(grammarService.findNext(3)).isNull();
    }
}