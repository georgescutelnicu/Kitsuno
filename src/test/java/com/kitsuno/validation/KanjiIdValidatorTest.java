package com.kitsuno.validation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KanjiIdValidatorTest {

    private final KanjiIdValidator validator = new KanjiIdValidator();

    @BeforeEach
    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private void currentRequestIs(String method) {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest(method, "/api/flashcards")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "GET", "DELETE", "PATCH"})
    void testIdIsRequiredForEveryMethodExceptPut(String method) {
        currentRequestIs(method);

        assertThat(validator.isValid(null, null)).isFalse();
        assertThat(validator.isValid(1, null)).isTrue();
    }

    @Test
    void testIdIsOptionalForPut() {
        currentRequestIs("PUT");

        assertThat(validator.isValid(null, null)).isTrue();
        assertThat(validator.isValid(1, null)).isTrue();
    }

    @Test
    void testZeroIdIsNotRejected() {
        currentRequestIs("POST");

        assertThat(validator.isValid(0, null)).isTrue();
    }

    @Test
    void testWithoutACurrentRequestItCurrentlyThrows() {
        assertThatThrownBy(() -> validator.isValid(1, null)).isInstanceOf(NullPointerException.class);
    }
}