package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;

// SP3: moves money between two accounts in ONE transaction: debit, credit, then the audit row.
//
//   debit  --+
//   credit --+-- all saved together by commit(), or none of it (rollback)
//   [savepoint]
//   audit  ----- if this fails, only this part is undone (rollback to the savepoint)
public class TransferService {
    private final ConnectionSource connections;
    private final AuditWriter audit;
    private final Runnable afterDebit;                   // a hook so a test can force an error mid-transfer

    public TransferService(ConnectionSource connections) {
        this(connections, AuditWriter.JDBC, () -> { });
    }

    public TransferService(ConnectionSource connections, AuditWriter audit, Runnable afterDebit) {
        this.connections = connections;
        this.audit = audit;
        this.afterDebit = afterDebit;
    }

    // returns true if the audit row was saved too, false if only the transfer was
    public boolean transfer(int from, int to, BigDecimal amount) throws TransferException, SQLException {
        check(from, to, amount);

        try (Connection connection = connections.get()) {
            connection.setAutoCommit(false);             // nothing is saved until commit()
            try {
                debit(connection, from, amount);
                afterDebit.run();                        // normally does nothing
                credit(connection, to, amount);

                boolean auditSaved = writeAudit(connection, from, to, amount);
                connection.commit();
                return auditSaved;
            } catch (TransferException | SQLException | RuntimeException e) {
                connection.rollback();                   // ANY failure: undo the debit and the credit
                throw e;
            }
        }
    }

    // The savepoint is a "save point" inside the transaction. In PostgreSQL, once a statement fails
    // the whole transaction is stuck and can't be committed, unless we roll back to a savepoint
    // taken before the failing statement. That's what keeps the transfer alive.
    private boolean writeAudit(Connection connection, int from, int to, BigDecimal amount) throws SQLException {
        Savepoint beforeAudit = connection.setSavepoint("before_audit");
        try {
            audit.write(connection, from, to, amount);
            connection.releaseSavepoint(beforeAudit);
            return true;
        } catch (SQLException e) {
            connection.rollback(beforeAudit);            // undoes only the audit insert
            System.err.println("WARNING: the audit row could not be saved: " + e.getMessage());
            return false;
        }
    }

    private static void debit(Connection connection, int id, BigDecimal amount) throws SQLException, TransferException {
        // "balance >= ?" in the same statement: the check and the change happen together,
        // so two transfers at the same moment can't both spend the same money
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE bank_account SET balance = balance - ? WHERE id = ? AND balance >= ?")) {
            update.setBigDecimal(1, amount);
            update.setInt(2, id);
            update.setBigDecimal(3, amount);
            if (update.executeUpdate() == 0) {
                throw new TransferException(exists(connection, id)
                        ? "account " + id + " doesn't have enough money"
                        : "account " + id + " doesn't exist");
            }
        }
    }

    private static void credit(Connection connection, int id, BigDecimal amount) throws SQLException, TransferException {
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE bank_account SET balance = balance + ? WHERE id = ?")) {
            update.setBigDecimal(1, amount);
            update.setInt(2, id);
            if (update.executeUpdate() == 0) {
                throw new TransferException("account " + id + " doesn't exist");
            }
        }
    }

    private static boolean exists(Connection connection, int id) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement("SELECT 1 FROM bank_account WHERE id = ?")) {
            select.setInt(1, id);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next();
            }
        }
    }

    private static void check(int from, int to, BigDecimal amount) throws TransferException {
        if (from == to) {
            throw new TransferException("the two accounts must be different");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new TransferException("the amount must be more than 0");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new TransferException("the amount can't have more than 2 decimal places");
        }
    }
}
