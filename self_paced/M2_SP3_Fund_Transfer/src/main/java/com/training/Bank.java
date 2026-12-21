package com.training;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

// The two tables. They have their own names, so they don't touch the "account" table from Day 24.
public final class Bank {
    private Bank() {
    }

    public static void createTables(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS bank_account (
                        id      SERIAL        PRIMARY KEY,
                        owner   VARCHAR(100)  NOT NULL,
                        balance NUMERIC(12,2) NOT NULL CHECK (balance >= 0)
                    )""");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS transfer_audit (
                        id           SERIAL        PRIMARY KEY,
                        from_account INT           NOT NULL,
                        to_account   INT           NOT NULL,
                        amount       NUMERIC(12,2) NOT NULL,
                        created_at   TIMESTAMP     NOT NULL DEFAULT now()
                    )""");
        }
    }
}
