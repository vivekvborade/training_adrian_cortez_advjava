package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

// 24.2: Force an error in the middle of the transfer and confirm the rollback.
public class problem2 {
    static final int FROM = 1;
    static final int TO = 2;
    static final BigDecimal AMOUNT = new BigDecimal("500");

    public static void main(String[] args) {
        try (Connection connection = Db.connect()) {
            Bank.setUp(connection);
            Bank.printBalances(connection, "Before:");

            connection.setAutoCommit(false);
            try {
                Bank.withdraw(connection, FROM, AMOUNT);
                Bank.printBalances(connection, "Halfway (money taken from account " + FROM + ", not yet added to " + TO + "):");

                // the "crash": in real life this could be a power cut or a lost network
                throw new IllegalStateException("simulated failure in the middle of the transfer");

            } catch (RuntimeException e) {
                System.out.println("ERROR: " + e.getMessage());
                connection.rollback();                   // undo the withdrawal
                System.out.println("Rolled back.");
            } finally {
                connection.setAutoCommit(true);
            }

            Bank.printBalances(connection, "After the rollback (the same as before):");
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        }
    }
}
