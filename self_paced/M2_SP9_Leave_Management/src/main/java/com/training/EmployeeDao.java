package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import javax.sql.DataSource;

public class EmployeeDao {
    private final DataSource dataSource;

    public EmployeeDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // a user and the stored hash of their password
    public record Account(User user, String passwordHash) {
    }

    public Optional<Account> findByUsername(String username) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement select = connection.prepareStatement(
                     "SELECT id, username, full_name, role, password_hash FROM leave_employee WHERE username = ?")) {
            select.setString(1, username);
            try (ResultSet row = select.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                User user = new User(row.getInt("id"), row.getString("username"), row.getString("full_name"),
                        Role.valueOf(row.getString("role")));
                return Optional.of(new Account(user, row.getString("password_hash")));
            }
        }
    }

    // Practice accounts, only if the table is empty. Two teams, so we can check that a
    // manager can't decide requests from the other team.
    //   Meera (manager): Adrian, Ravi        Suresh (manager): Priya
    public void addPracticeAccountsIfEmpty() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            try (var count = connection.createStatement().executeQuery("SELECT COUNT(*) FROM leave_employee")) {
                count.next();
                if (count.getInt(1) > 0) {
                    return;
                }
            }
            int meera = insert(connection, "meera", "Meera Iyer", Role.MANAGER, null, "manager123");
            int suresh = insert(connection, "suresh", "Suresh Rao", Role.MANAGER, null, "manager456");
            insert(connection, "adrian", "Adrian Cortez", Role.EMPLOYEE, meera, "java123");
            insert(connection, "ravi", "Ravi Kumar", Role.EMPLOYEE, meera, "ravi123");
            insert(connection, "priya", "Priya Sharma", Role.EMPLOYEE, suresh, "priya123");
        }
    }

    private static int insert(Connection connection, String username, String name, Role role, Integer managerId,
                              String password) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO leave_employee (username, full_name, role, manager_id, password_hash)
                VALUES (?, ?, ?, ?, ?) RETURNING id""")) {
            insert.setString(1, username);
            insert.setString(2, name);
            insert.setString(3, role.name());
            insert.setObject(4, managerId);                     // setObject accepts null for "no manager"
            insert.setString(5, PasswordHasher.hash(password.toCharArray()));
            try (ResultSet row = insert.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        }
    }
}
