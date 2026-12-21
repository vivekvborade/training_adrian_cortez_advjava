package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

// Writes the audit row. It is passed in, so a test can give one that fails on purpose.
@FunctionalInterface
public interface AuditWriter {
    void write(Connection connection, int from, int to, BigDecimal amount) throws SQLException;

    AuditWriter JDBC = (connection, from, to, amount) -> {
        try (var insert = connection.prepareStatement(
                "INSERT INTO transfer_audit (from_account, to_account, amount) VALUES (?, ?, ?)")) {
            insert.setInt(1, from);
            insert.setInt(2, to);
            insert.setBigDecimal(3, amount);
            insert.executeUpdate();
        }
    };
}
