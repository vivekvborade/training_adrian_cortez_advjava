package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class UserStoreTest {
    private static UserStore users;

    @BeforeAll
    static void create() {
        users = new UserStore();                               // hashing takes a moment, so only once
    }

    @Test
    void theRightPasswordLogsIn() {
        assertEquals("Student", users.authenticate("adrian", "java123").orElseThrow().role());
    }

    @Test
    void aWrongPasswordOrUnknownUserIsRefused() {
        assertTrue(users.authenticate("adrian", "JAVA123").isEmpty());
        assertTrue(users.authenticate("adrian", "").isEmpty());
        assertTrue(users.authenticate("nobody", "java123").isEmpty());
    }
}
