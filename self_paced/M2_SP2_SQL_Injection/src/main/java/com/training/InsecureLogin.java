package com.training;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

// THE BROKEN VERSION - do not copy this into a real program.
// The username and password are glued into the SQL text, so whatever the user types becomes part
// of the SQL itself. A quote (') ends the string early, and the rest is run as SQL.
final class InsecureLogin {
    private InsecureLogin() {
    }

    // returns the username that was logged in as, or empty if the login failed
    static Optional<String> login(Connection connection, String username, String password) throws SQLException {
        String sql = "SELECT username FROM insecure_user WHERE username = '" + username
                + "' AND password = '" + password + "'";
        System.out.println("  SQL sent: " + sql);

        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            return rows.next() ? Optional.of(rows.getString("username")) : Optional.empty();
        }
    }
}
