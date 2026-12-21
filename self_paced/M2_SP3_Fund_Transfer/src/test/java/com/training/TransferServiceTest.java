package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// These tests use a real PostgreSQL database (from db.properties). They empty and refill the
// bank_account and transfer_audit tables, so point db.properties at a practice database.
// Without db.properties they are skipped, not failed.
class TransferServiceTest {
    private static Db db;

    @BeforeAll
    static void connect() {
        try {
            db = Db.fromProperties();
        } catch (SQLException e) {
            assumeTrue(false, "skipped: " + e.getMessage());
        }
    }

    // a fresh start for every test: account 1 has 1000, account 2 has 500
    @BeforeEach
    void resetTables() throws SQLException {
        try (Connection connection = db.connect(); Statement statement = connection.createStatement()) {
            Bank.createTables(connection);
            statement.executeUpdate("TRUNCATE bank_account, transfer_audit RESTART IDENTITY");
            statement.executeUpdate("INSERT INTO bank_account (owner, balance) VALUES ('One', 1000), ('Two', 500)");
        }
    }

    @Test
    void aTransferMovesTheMoneyAndWritesTheAudit() throws Exception {
        boolean audited = new TransferService(db::connect).transfer(1, 2, new BigDecimal("300"));

        assertTrue(audited);
        assertEquals(new BigDecimal("700.00"), balance(1));
        assertEquals(new BigDecimal("800.00"), balance(2));
        assertEquals(1, count("transfer_audit"));
    }

    // the test the problem asks for: an error after the debit, before the credit
    @Test
    void anErrorInTheMiddleRollsBackTheDebit() throws SQLException {
        Runnable crash = () -> {
            throw new IllegalStateException("simulated crash between debit and credit");
        };
        TransferService service = new TransferService(db::connect, AuditWriter.JDBC, crash);

        assertThrows(IllegalStateException.class, () -> service.transfer(1, 2, new BigDecimal("300")));

        assertEquals(new BigDecimal("1000.00"), balance(1));   // the 300 is back
        assertEquals(new BigDecimal("500.00"), balance(2));
        assertEquals(0, count("transfer_audit"));
    }

    @Test
    void notEnoughMoneyChangesNothing() throws Exception {
        TransferException e = assertThrows(TransferException.class,
                () -> new TransferService(db::connect).transfer(2, 1, new BigDecimal("500.01")));

        assertEquals("account 2 doesn't have enough money", e.getMessage());
        assertEquals(new BigDecimal("1000.00"), balance(1));
        assertEquals(new BigDecimal("500.00"), balance(2));
        assertEquals(0, count("transfer_audit"));
    }

    @Test
    void theWholeBalanceCanBeSent() throws Exception {
        new TransferService(db::connect).transfer(2, 1, new BigDecimal("500"));

        assertEquals(new BigDecimal("0.00"), balance(2));
        assertEquals(new BigDecimal("1500.00"), balance(1));
    }

    @Test
    void aMissingTargetAccountRollsBackTheDebit() throws Exception {
        TransferException e = assertThrows(TransferException.class,
                () -> new TransferService(db::connect).transfer(1, 99, new BigDecimal("100")));

        assertEquals("account 99 doesn't exist", e.getMessage());
        assertEquals(new BigDecimal("1000.00"), balance(1));    // debited, then rolled back
    }

    @Test
    void aMissingSourceAccountIsReported() {
        TransferException e = assertThrows(TransferException.class,
                () -> new TransferService(db::connect).transfer(99, 1, new BigDecimal("100")));

        assertEquals("account 99 doesn't exist", e.getMessage());
    }

    // the savepoint: the audit insert fails inside the database, but the transfer is still saved
    @Test
    void aFailedAuditDoesNotCancelTheTransfer() throws Exception {
        AuditWriter broken = (connection, from, to, amount) -> {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("INSERT INTO table_that_does_not_exist VALUES (1)");   // a real SQL error
            }
        };

        boolean audited = new TransferService(db::connect, broken, () -> { }).transfer(1, 2, new BigDecimal("250"));

        assertFalse(audited);
        assertEquals(new BigDecimal("750.00"), balance(1));
        assertEquals(new BigDecimal("750.00"), balance(2));
        assertEquals(0, count("transfer_audit"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-50", "10.005"})
    void badAmountsAreRefused(String amount) {
        assertThrows(TransferException.class,
                () -> new TransferService(db::connect).transfer(1, 2, new BigDecimal(amount)));
    }

    @Test
    void theSameAccountTwiceIsRefused() {
        assertThrows(TransferException.class,
                () -> new TransferService(db::connect).transfer(1, 1, new BigDecimal("10")));
    }

    private static BigDecimal balance(int id) throws SQLException {
        try (Connection connection = db.connect(); Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT balance FROM bank_account WHERE id = " + id)) {
            rows.next();
            return rows.getBigDecimal(1);
        }
    }

    private static int count(String table) throws SQLException {
        try (Connection connection = db.connect(); Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rows.next();
            return rows.getInt(1);
        }
    }
}
