package com.kitsuno.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailValidatorTest {

    private final EmailValidator validator = new EmailValidator();

    @ParameterizedTest
    @ValueSource(strings = {
            "user1@example.com",
            "first.last@example.com",
            "user+tag@example.com",
            "user_name@example.com",
            "user-name@example.com",
            "USER@EXAMPLE.COM",
            "a@b.co",
            "user@sub.example.com",
            "user@example.co.uk",
            "user@ex-ample.com"
    })
    void testValidEmails(String email) {
        assertThat(validator.isValid(email, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "plainaddress",
            "@example.com",
            "user@",
            "user@example",
            "user@example.c",
            "user@example.123",
            "user@@example.com",
            "user@example..com",
            ".user@example.com",
            "user.@example.com",
            "user..name@example.com",
            "user name@example.com",
            "user@exam_ple.com",
            " user@example.com",
            "user@example.com ",
            "üser@example.com"
    })
    void testInvalidEmails(String email) {
        assertThat(validator.isValid(email, null)).isFalse();
    }

    @Test
    void testNullEmailCurrentlyThrows() {
        assertThatThrownBy(() -> validator.isValid(null, null)).isInstanceOf(NullPointerException.class);
    }
}