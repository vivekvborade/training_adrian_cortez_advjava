package com.training;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.postgresql.ds.PGSimpleDataSource;

// Model: reads employees from PostgreSQL, using the settings in db.properties
final class EmployeeDao {
    private final PGSimpleDataSource dataSource = new PGSimpleDataSource();

    EmployeeDao() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = EmployeeDao.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new SQLException("db.properties not found. Copy db.properties.example to "
                        + "src/main/resources/db.properties, put in your own settings and rebuild the WAR.");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("could not read db.properties", e);
        }
        // A DataSource from the driver itself. In a web app this is safer than DriverManager,
        // because the driver lives inside the WAR, not in Tomcat's own lib folder.
        dataSource.setURL(settings.getProperty("url"));
        dataSource.setUser(settings.getProperty("user"));
        dataSource.setPassword(settings.getProperty("password"));
    }

    List<Employee> findAll() throws SQLException {
        List<Employee> employees = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement select = connection.prepareStatement(
                     "SELECT id, name, email, department, salary, joining_date FROM employee ORDER BY id");
             ResultSet rows = select.executeQuery()) {
            while (rows.next()) {
                employees.add(new Employee(rows.getInt("id"), rows.getString("name"), rows.getString("email"),
                        rows.getString("department"), rows.getBigDecimal("salary"),
                        rows.getObject("joining_date", java.time.LocalDate.class)));
            }
        }
        return employees;
    }
}
