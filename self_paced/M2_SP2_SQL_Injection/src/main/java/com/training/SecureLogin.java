package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

// THE FIXED VERSION
// 1. PreparedStatement: the SQL is fixed, and the username is sent separately as data. However many
//    quotes it contains, it can only ever be compared with the username column.
// 2. The password is never in the SQL at all. We load the user's stored hash and check the typed
//    password against it in Java.
final class SecureLogin {
    private SecureLogin() {
    }

    static Optional<String> login(Connection connection, String username, char[] password) throws SQLException {
        String storedHash = null;
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT password_hash FROM secure_user WHERE username = ?")) {
            select.setString(1, username);               // sent as data, never as SQL
            try (ResultSet rows = select.executeQuery()) {
                if (rows.next()) {
                    storedHash = rows.getString("password_hash");
                }
            }
        }

        if (storedHash == null) {
            PasswordHasher.checkDummy(password);         // same amount of work as a real check
            return Optional.empty();
        }
        return PasswordHasher.matches(password, storedHash) ? Optional.of(username) : Optional.empty();
    }
}
