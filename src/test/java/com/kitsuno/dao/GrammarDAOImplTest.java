package com.kitsuno.dao;

import com.kitsuno.entity.Grammar;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ComponentScan(basePackages = "com.kitsuno.dao")
@Sql(scripts = "/grammar_data.sql")
class GrammarDAOImplTest {

    private static final int UNKNOWN_ID = 999_999;

    @Autowired
    private GrammarDAO grammarDAO;

    private List<Grammar> lessons() {
        List<Grammar> lessons = grammarDAO.findAll();
        assertThat(lessons).hasSize(3);
        return lessons;
    }

    @Test
    void testFindAllIsOrderedById() {
        List<Grammar> result = grammarDAO.findAll();

        assertThat(result).extracting(Grammar::getTitle)
                .containsExactly("State of being", "Negative verbs", "Te form");
        assertThat(result).extracting(Grammar::getId).isSorted();
    }

    @Test
    void testFindByIdExisting() {
        int secondId = lessons().get(1).getId();

        Grammar result = grammarDAO.findById(secondId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(secondId);
        assertThat(result.getTitle()).isEqualTo("Negative verbs");
        assertThat(result.getContent()).isEqualTo("<p>Two</p>");
    }

    @Test
    void testFindByIdNonExisting() {
        assertThat(grammarDAO.findById(UNKNOWN_ID)).isNull();
    }

    @Test
    void testFindPreviousOfMiddleLesson() {
        List<Grammar> lessons = lessons();

        Grammar previous = grammarDAO.findPrevious(lessons.get(1).getId());

        assertThat(previous).isNotNull();
        assertThat(previous.getTitle()).isEqualTo("State of being");
    }

    @Test
    void testFindPreviousOfLastLesson() {
        List<Grammar> lessons = lessons();

        Grammar previous = grammarDAO.findPrevious(lessons.get(2).getId());

        assertThat(previous).isNotNull();
        assertThat(previous.getTitle()).isEqualTo("Negative verbs");
    }

    @Test
    void testFindPreviousOfFirstLessonIsNull() {
        assertThat(grammarDAO.findPrevious(lessons().get(0).getId())).isNull();
    }

    @Test
    void testFindNextOfMiddleLesson() {
        List<Grammar> lessons = lessons();

        Grammar next = grammarDAO.findNext(lessons.get(1).getId());

        assertThat(next).isNotNull();
        assertThat(next.getTitle()).isEqualTo("Te form");
    }

    @Test
    void testFindNextOfFirstLesson() {
        List<Grammar> lessons = lessons();

        Grammar next = grammarDAO.findNext(lessons.get(0).getId());

        assertThat(next).isNotNull();
        assertThat(next.getTitle()).isEqualTo("Negative verbs");
    }

    @Test
    void testFindNextOfLastLessonIsNull() {
        assertThat(grammarDAO.findNext(lessons().get(2).getId())).isNull();
    }

    @Test
    void testFindPreviousAndNextAroundAnUnknownId() {
        assertThat(grammarDAO.findPrevious(UNKNOWN_ID).getTitle()).isEqualTo("Te form");
        assertThat(grammarDAO.findNext(UNKNOWN_ID)).isNull();
    }
}