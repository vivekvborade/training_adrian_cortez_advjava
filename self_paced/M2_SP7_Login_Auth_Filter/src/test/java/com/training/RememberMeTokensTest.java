package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class RememberMeTokensTest {
    private Instant now = Instant.parse("2026-12-20T10:00:00Z");
    private final Clock clock = new Clock() {                 // a clock the test can move forward
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    };
    private final RememberMeTokens tokens = new RememberMeTokens(clock, Duration.ofDays(14));

    @Test
    void aTokenLogsInAndIsReplacedByANewOne() {
        String cookie = tokens.issue("adrian");

        RememberMeTokens.Login login = tokens.use(cookie).orElseThrow();

        assertEquals("adrian", login.username());
        assertNotEquals(cookie, login.newCookieValue());
        assertEquals(1, tokens.size());                        // the old one is gone, the new one is there
    }

    @Test
    void aTokenWorksOnlyOnce() {
        String cookie = tokens.issue("adrian");
        tokens.use(cookie);

        assertTrue(tokens.use(cookie).isEmpty());
    }

    @Test
    void theNewTokenWorks() {
        String second = tokens.use(tokens.issue("adrian")).orElseThrow().newCookieValue();

        assertEquals("adrian", tokens.use(second).orElseThrow().username());
    }

    @Test
    void anExpiredTokenIsRefused() {
        String cookie = tokens.issue("adrian");
        now = now.plus(Duration.ofDays(14)).plusSeconds(1);

        assertTrue(tokens.use(cookie).isEmpty());
    }

    @Test
    void aTokenStillWorksJustBeforeItExpires() {
        String cookie = tokens.issue("adrian");
        now = now.plus(Duration.ofDays(14));

        assertTrue(tokens.use(cookie).isPresent());
    }

    @Test
    void aWrongValidatorIsRefusedAndKillsTheToken() {
        String cookie = tokens.issue("adrian");
        String selector = cookie.substring(0, cookie.indexOf('.'));

        assertTrue(tokens.use(selector + ".guessed").isEmpty());
        assertTrue(tokens.use(cookie).isEmpty());              // even the real cookie is dead now
    }

    @Test
    void revokeStopsATokenAtOnce() {
        String cookie = tokens.issue("adrian");
        tokens.revoke(cookie);

        assertTrue(tokens.use(cookie).isEmpty());
        assertEquals(0, tokens.size());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "no-dot", ".", "abc.", ".abc", "a.b.c"})
    void badCookieValuesAreRefused(String value) {
        tokens.issue("adrian");

        assertTrue(tokens.use(value).isEmpty());
        assertEquals(1, tokens.size());                        // and nothing else was touched
    }

    @Test
    void theServerDoesNotStoreTheSecretPart() {
        String cookie = tokens.issue("adrian");
        String validator = cookie.substring(cookie.indexOf('.') + 1);

        assertTrue(validator.length() >= 40);                  // 32 random bytes
        assertEquals(-1, tokens.toString().indexOf(validator));
    }
}
