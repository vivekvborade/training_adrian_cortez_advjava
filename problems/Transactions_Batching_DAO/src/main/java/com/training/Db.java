package com.training;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Reads src/main/resources/db.properties, so no password is written in the code.
public final class Db {
    static final String NO_SUCH_TABLE = "42P01";
    static final String DUPLICATE = "23505";

    private Db() {
    }

    static Properties settings() throws SQLException {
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
        return settings;
    }

    // opens a brand-new connection every time (24.5 replaces this with a pool)
    public static Connection connect() throws SQLException {
        Properties s = settings();
        return DriverManager.getConnection(s.getProperty("url"), s.getProperty("user"), s.getProperty("password"));
    }

    static String explain(SQLException e) {
        if ("28P01".equals(e.getSQLState())) {
            return "wrong user name or password. Check db.properties.";
        }
        if ("08001".equals(e.getSQLState())) {
            return "could not reach the database. Is PostgreSQL running, and is the url in db.properties right?";
        }
        return e.getMessage();
    }
}
