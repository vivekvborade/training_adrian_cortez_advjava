package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// The account table and the transfer steps, shared by problem1 and problem2.
final class Bank {
    private Bank() {
    }

    // creates the table, and two accounts with Rs 1,000 each if there are none yet
    static void setUp(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS account (
                        id      SERIAL        PRIMARY KEY,
                        owner   VARCHAR(100)  NOT NULL,
                        balance NUMERIC(12,2) NOT NULL CHECK (balance >= 0)
                    )""");
            try (ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM account")) {
                rows.next();
                if (rows.getInt(1) == 0) {
                    statement.executeUpdate("INSERT INTO account (owner, balance) VALUES ('Ravi', 1000), ('Priya', 1000)");
                }
            }
        }
    }

    static void printBalances(Connection connection, String title) throws SQLException {
        System.out.println(title);
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id, owner, balance FROM account ORDER BY id")) {
            while (rows.next()) {
                System.out.printf("  %d  %-10s Rs %,12.2f%n", rows.getInt("id"), rows.getString("owner"), rows.getBigDecimal("balance"));
            }
        }
    }

    // takes the money only if there is enough; returns false if the account is missing or too low
    static boolean withdraw(Connection connection, int id, BigDecimal amount) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE account SET balance = balance - ? WHERE id = ? AND balance >= ?")) {
            update.setBigDecimal(1, amount);
            update.setInt(2, id);
            update.setBigDecimal(3, amount);
            return update.executeUpdate() == 1;
        }
    }

    static boolean deposit(Connection connection, int id, BigDecimal amount) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE account SET balance = balance + ? WHERE id = ?")) {
            update.setBigDecimal(1, amount);
            update.setInt(2, id);
            return update.executeUpdate() == 1;
        }
    }
}
