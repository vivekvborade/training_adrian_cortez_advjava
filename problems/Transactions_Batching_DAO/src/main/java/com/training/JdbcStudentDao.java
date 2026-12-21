package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// 24.4: the StudentDao that uses JDBC and PostgreSQL
public class JdbcStudentDao implements StudentDao {
    private final ConnectionSource connections;

    public JdbcStudentDao(ConnectionSource connections) throws SQLException {
        this.connections = connections;
        try (Connection connection = connections.get();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS student (
                        id    SERIAL       PRIMARY KEY,
                        name  VARCHAR(100) NOT NULL,
                        email VARCHAR(100) NOT NULL UNIQUE
                    )""");
        }
    }

    @Override
    public Student save(Student student) throws SQLException {
        try (Connection connection = connections.get();
             PreparedStatement insert = connection.prepareStatement(
                     "INSERT INTO student (name, email) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, student.name());
            insert.setString(2, student.email());
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                keys.next();
                return new Student(keys.getInt(1), student.name(), student.email());
            }
        }
    }

    @Override
    public Optional<Student> findById(int id) throws SQLException {
        try (Connection connection = connections.get();
             PreparedStatement select = connection.prepareStatement("SELECT id, name, email FROM student WHERE id = ?")) {
            select.setInt(1, id);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next() ? Optional.of(toStudent(rows)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Student> findAll() throws SQLException {
        List<Student> students = new ArrayList<>();
        try (Connection connection = connections.get();
             PreparedStatement select = connection.prepareStatement("SELECT id, name, email FROM student ORDER BY id");
             ResultSet rows = select.executeQuery()) {
            while (rows.next()) {
                students.add(toStudent(rows));
            }
        }
        return students;
    }

    @Override
    public boolean delete(int id) throws SQLException {
        try (Connection connection = connections.get();
             PreparedStatement delete = connection.prepareStatement("DELETE FROM student WHERE id = ?")) {
            delete.setInt(1, id);
            return delete.executeUpdate() == 1;
        }
    }

    // one row of the results -> one Student
    private static Student toStudent(ResultSet row) throws SQLException {
        return new Student(row.getInt("id"), row.getString("name"), row.getString("email"));
    }
}
