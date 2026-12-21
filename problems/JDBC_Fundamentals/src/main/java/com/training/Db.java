package com.training;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Opens a connection using src/main/resources/db.properties, so no password is written in the code.
public final class Db {
    private Db() {
    }

    public static Connection connect() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = Db.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new SQLException("db.properties not found. Copy db.properties.example to "
                        + "src/main/resources/db.properties and put in your own settings.");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("could not read db.properties", e);
        }
        return DriverManager.getConnection(
                settings.getProperty("url"), settings.getProperty("user"), settings.getProperty("password"));
    }

    // PostgreSQL error codes we explain to the user
    static final String NO_SUCH_TABLE = "42P01";
    static final String DUPLICATE = "23505";

    // a short, clear message for the errors a beginner is most likely to hit
    static String explain(SQLException e) {
        if (NO_SUCH_TABLE.equals(e.getSQLState())) {
            return "the student table doesn't exist yet. Run problem2 first.";
        }
        if ("28P01".equals(e.getSQLState())) {
            return "wrong user name or password. Check db.properties.";
        }
        if ("08001".equals(e.getSQLState())) {
            return "could not reach the database. Is PostgreSQL running, and is the url in db.properties right?";
        }
        return e.getMessage();
    }
}
