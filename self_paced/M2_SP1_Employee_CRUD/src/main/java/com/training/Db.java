package com.training;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Reads the database settings from src/main/resources/db.properties, so no password is in the code.
final class Db {
    private final String url;
    private final String user;
    private final String password;

    private Db(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    static Db fromProperties() throws SQLException {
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
        String url = settings.getProperty("url");
        if (url == null || url.isBlank()) {
            throw new SQLException("db.properties has no url line");
        }
        return new Db(url.trim(), settings.getProperty("user"), settings.getProperty("password"));
    }

    Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    // short messages for the errors a user is most likely to hit
    static String explain(SQLException e) {
        return switch (String.valueOf(e.getSQLState())) {
            case "23505" -> "another employee already has that email.";
            case "28P01" -> "wrong database user name or password. Check db.properties.";
            case "08001" -> "could not reach the database. Is PostgreSQL running, and is the url in db.properties right?";
            case "3D000" -> "that database doesn't exist. Check the url in db.properties.";
            default -> e.getMessage();
        };
    }
}
