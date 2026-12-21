package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

// Creates two practice tables with the same made-up users:
//   insecure_user - passwords stored as plain text (the mistake)
//   secure_user   - only a salted hash of each password
final class UserTables {
    // practice accounts for this demo only
    static final String[][] USERS = { {"admin", "Adm1n!Secret"}, {"alice", "wonderland42"}, {"bob", "builder#99"} };

    private UserTables() {
    }

    static void setUp(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DROP TABLE IF EXISTS insecure_user");
            statement.executeUpdate("DROP TABLE IF EXISTS secure_user");
            statement.executeUpdate("""
                    CREATE TABLE insecure_user (
                        id       SERIAL       PRIMARY KEY,
                        username VARCHAR(50)  NOT NULL UNIQUE,
                        password VARCHAR(100) NOT NULL
                    )""");
            statement.executeUpdate("""
                    CREATE TABLE secure_user (
                        id            SERIAL       PRIMARY KEY,
                        username      VARCHAR(50)  NOT NULL UNIQUE,
                        password_hash VARCHAR(200) NOT NULL
                    )""");
        }
        try (PreparedStatement plain = connection.prepareStatement("INSERT INTO insecure_user (username, password) VALUES (?, ?)");
             PreparedStatement hashed = connection.prepareStatement("INSERT INTO secure_user (username, password_hash) VALUES (?, ?)")) {
            for (String[] user : USERS) {
                plain.setString(1, user[0]);
                plain.setString(2, user[1]);
                plain.executeUpdate();
                hashed.setString(1, user[0]);
                hashed.setString(2, PasswordHasher.hash(user[1].toCharArray()));
                hashed.executeUpdate();
            }
        }
    }
}
