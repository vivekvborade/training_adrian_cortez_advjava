package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AuthTest {
    // what "next" asks for | where the user is really sent
    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "/auth/app/profile          | /auth/app/profile",
            "/auth/app/profile?tab=a    | /auth/app/profile?tab=a",
            "NULL                       | /auth/app/home",
            "https://evil.example/      | /auth/app/home",
            "//evil.example/auth/app/   | /auth/app/home",
            "/auth/login                | /auth/app/home",
            "/other/app/home            | /auth/app/home",
            "/auth/app//evil.example    | /auth/app/home",
            "/auth/app/\\evil.example   | /auth/app/home"})
    void onlyOurOwnAppPagesAreAllowedAfterLogin(String next, String expected) {
        assertEquals(expected, Auth.safeNext("/auth", next));
    }
}
