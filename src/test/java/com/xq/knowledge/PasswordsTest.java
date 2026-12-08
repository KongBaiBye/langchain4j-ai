package com.xq.knowledge;

import com.xq.knowledge.utils.Passwords;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordsTest {

    @Test
    void acceptsLetterAndDigit() {
        assertDoesNotThrow(() -> Passwords.assertStrong("admin123"));
    }

    @Test
    void rejectsShortOrSimple() {
        assertThrows(IllegalArgumentException.class, () -> Passwords.assertStrong("abc12"));
        assertThrows(IllegalArgumentException.class, () -> Passwords.assertStrong("abcdefgh"));
        assertThrows(IllegalArgumentException.class, () -> Passwords.assertStrong("12345678"));
    }
}
