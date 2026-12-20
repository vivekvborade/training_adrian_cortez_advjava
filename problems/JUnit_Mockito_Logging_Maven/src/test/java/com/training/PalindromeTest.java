package com.training;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PalindromeTest {
    // 21.3: runs once for each of the 5 strings
    @ParameterizedTest
    @ValueSource(strings = { "level", "radar", "noon", "Racecar", "A man, a plan, a canal: Panama" })
    void acceptsPalindromes(String text) {
        assertTrue(Palindrome.isPalindrome(text));
    }

    @Test
    void rejectsOtherWords() {
        assertFalse(Palindrome.isPalindrome("hello"));
    }
}
