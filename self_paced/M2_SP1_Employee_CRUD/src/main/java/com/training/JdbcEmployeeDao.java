package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// The EmployeeDao that uses JDBC. Every method opens its own connection and closes everything
// with try-with-resources, even when something goes wrong.
public class JdbcEmployeeDao implements EmployeeDao {
    private static final String COLUMNS = "id, name, email, department, salary, joining_date";

    private final Db db;

    JdbcEmployeeDao(Db db) throws SQLException {
        this.db = db;
        createTableIfMissing();
    }

    private void createTableIfMissing() throws SQLException {
        try (Connection connection = db.connect();
             Statement statement = connection.createStatement()) {
            // a plain Statement is fine here: nothing in this SQL comes from the user
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS employee (
                        id           SERIAL        PRIMARY KEY,
                        name         VARCHAR(100)  NOT NULL,
                        email        VARCHAR(100)  NOT NULL UNIQUE,
                        department   VARCHAR(50)   NOT NULL,
                        salary       NUMERIC(12,2) NOT NULL CHECK (salary >= 0),
                        joining_date DATE          NOT NULL
                    )""");
        }
    }

    @Override
    public Employee add(Employee employee) throws SQLException {
        String sql = "INSERT INTO employee (name, email, department, salary, joining_date) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = db.connect();
             PreparedStatement insert = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(insert, employee);
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                keys.next();
                return employee.withId(keys.getInt(1));
            }
        }
    }

    @Override
    public boolean update(Employee employee) throws SQLException {
        String sql = "UPDATE employee SET name = ?, email = ?, department = ?, salary = ?, joining_date = ? WHERE id = ?";
        try (Connection connection = db.connect();
             PreparedStatement update = connection.prepareStatement(sql)) {
            fill(update, employee);
            update.setInt(6, employee.id());
            return update.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(int id) throws SQLException {
        try (Connection connection = db.connect();
             PreparedStatement delete = connection.prepareStatement("DELETE FROM employee WHERE id = ?")) {
            delete.setInt(1, id);
            return delete.executeUpdate() == 1;
        }
    }

    @Override
    public Optional<Employee> findById(int id) throws SQLException {
        try (Connection connection = db.connect();
             PreparedStatement select = connection.prepareStatement("SELECT " + COLUMNS + " FROM employee WHERE id = ?")) {
            select.setInt(1, id);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next() ? Optional.of(toEmployee(rows)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Employee> findByDepartment(String department) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM employee WHERE LOWER(department) = LOWER(?) ORDER BY name, id";
        try (Connection connection = db.connect();
             PreparedStatement select = connection.prepareStatement(sql)) {
            select.setString(1, department);
            try (ResultSet rows = select.executeQuery()) {
                List<Employee> employees = new ArrayList<>();
                while (rows.next()) {
                    employees.add(toEmployee(rows));
                }
                return employees;
            }
        }
    }

    @Override
    public List<String> departments() throws SQLException {
        try (Connection connection = db.connect();
             PreparedStatement select = connection.prepareStatement(
                     "SELECT MIN(department) FROM employee GROUP BY LOWER(department) ORDER BY LOWER(department)");
             ResultSet rows = select.executeQuery()) {
            List<String> names = new ArrayList<>();
            while (rows.next()) {
                names.add(rows.getString(1));
            }
            return names;
        }
    }

    // the ? marks 1 to 5 are the same for INSERT and UPDATE
    private static void fill(PreparedStatement statement, Employee e) throws SQLException {
        statement.setString(1, e.name());
        statement.setString(2, e.email());
        statement.setString(3, e.department());
        statement.setBigDecimal(4, e.salary());
        statement.setObject(5, e.joiningDate());          // LocalDate -> SQL DATE
    }

    private static Employee toEmployee(ResultSet row) throws SQLException {
        return new Employee(row.getInt("id"), row.getString("name"), row.getString("email"),
                row.getString("department"), row.getBigDecimal("salary"),
                row.getObject("joining_date", java.time.LocalDate.class));
    }
}
