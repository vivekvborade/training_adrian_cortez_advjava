package com.training;

import java.util.Map;
import java.util.Optional;

// The practice accounts. Only password HASHES are kept; the plain passwords below are hashed once at start-up.
public class UserStore {
    private record Account(User user, String passwordHash) {
    }

    private final Map<String, Account> accounts = Map.of(
            "adrian", new Account(new User("adrian", "Adrian", "Student"), PasswordHasher.hash("java123".toCharArray())),
            "admin", new Account(new User("admin", "Administrator", "Admin"), PasswordHasher.hash("admin123".toCharArray())));

    public Optional<User> authenticate(String username, String password) {
        Account account = accounts.get(username);
        if (account == null) {
            PasswordHasher.checkDummy(password.toCharArray());    // takes as long as a real check: no hint the name is wrong
            return Optional.empty();
        }
        return PasswordHasher.matches(password.toCharArray(), account.passwordHash())
                ? Optional.of(account.user()) : Optional.empty();
    }

    public Optional<User> find(String username) {
        return Optional.ofNullable(accounts.get(username)).map(Account::user);
    }
}
