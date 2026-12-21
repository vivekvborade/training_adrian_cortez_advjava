package com.training;

import java.util.Map;

// The people who can log in. These are made-up practice accounts.
// A real application keeps users in a database and stores only a hash of each password.
final class Users {
    private static final Map<String, String> PASSWORDS = Map.of(
            "adrian", "java123",
            "admin", "admin123");

    private Users() {
    }

    static boolean check(String username, String password) {
        String expected = PASSWORDS.get(username);
        return expected != null && expected.equals(password);
    }
}
