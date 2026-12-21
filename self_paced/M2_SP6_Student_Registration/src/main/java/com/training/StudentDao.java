package com.training;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import org.postgresql.ds.PGSimpleDataSource;

// Saves registrations in PostgreSQL, using the settings in db.properties
public class StudentDao {
    private final PGSimpleDataSource dataSource = new PGSimpleDataSource();

    public StudentDao() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = StudentDao.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new SQLException("db.properties not found. Copy db.properties.example to "
                        + "src/main/resources/db.properties, put in your own settings and rebuild the WAR.");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("could not read db.properties", e);
        }
        dataSource.setURL(settings.getProperty("url"));
        dataSource.setUser(settings.getProperty("user"));
        dataSource.setPassword(settings.getProperty("password"));
    }

    public void createTable() throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS student_registration (
                        id            SERIAL       PRIMARY KEY,
                        name          VARCHAR(60)  NOT NULL,
                        email         VARCHAR(100) NOT NULL UNIQUE,
                        course        VARCHAR(50)  NOT NULL,
                        phone         CHAR(10)     NOT NULL,
                        registered_at TIMESTAMP    NOT NULL DEFAULT now()
                    )""");
        }
    }

    // only call this with a form that passed StudentValidator; returns the new id
    public int save(StudentForm form) throws SQLException, DuplicateEmailException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement insert = connection.prepareStatement(
                     "INSERT INTO student_registration (name, email, course, phone) VALUES (?, ?, ?, ?) RETURNING id")) {
            StudentForm saved = form.normalized();
            insert.setString(1, saved.name());
            insert.setString(2, saved.email());
            insert.setString(3, saved.course());
            insert.setString(4, saved.phone());
            try (ResultSet rows = insert.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {   // UNIQUE broken: the email is already in the table
                throw new DuplicateEmailException();
            }
            throw e;
        }
    }
}
