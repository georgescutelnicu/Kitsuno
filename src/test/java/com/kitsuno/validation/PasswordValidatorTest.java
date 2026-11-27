package com.kitsuno.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordValidatorTest {

    private final PasswordValidator validator = new PasswordValidator();

    @ParameterizedTest
    @ValueSource(strings = {"!", "@", "#", "$", "%", "^", "&", "*", "(", ")", "_", "+", "=", "."})
    void testEveryAllowedSpecialCharacterIsAccepted(String special) {
        assertThat(validator.isValid("a1" + special, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Password.1",
            "abc1!",
            "1a_",
            "A1+",
            "Password1.withMoreThanEighteenCharacters"
    })
    void testValidPasswords(String password) {
        assertThat(validator.isValid(password, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Password.",
            "12345.!",
            "Password1",
            "!!!!",
            "",
            "Password1-",
            "Password1?",
            "Password1 ",
            "パスワード1.",
            "abc\n1.",
            "Pass word1.",
            " Password1.",
            "Pass\tword1.",
            "あa1.",
            "Password1.é"
    })
    void testInvalidPasswords(String password) {
        assertThat(validator.isValid(password, null)).isFalse();
    }

    @Test
    void testNullPasswordCurrentlyThrows() {
        assertThatThrownBy(() -> validator.isValid(null, null)).isInstanceOf(NullPointerException.class);
    }
}