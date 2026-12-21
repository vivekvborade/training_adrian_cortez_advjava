package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Scanner;

// 24.1: Transfer Rs 500 between two accounts in one transaction.
public class problem1 {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try (Connection connection = Db.connect()) {
            Bank.setUp(connection);
            Bank.printBalances(connection, "Before:");

            int from = Input.readInt(sc, "From account id: ");
            int to = Input.readInt(sc, "To account id: ");
            BigDecimal amount = Input.readAmount(sc, "Amount (Enter for 500): ", new BigDecimal("500"));
            if (from == to) {
                System.out.println("The two accounts must be different.");
                return;
            }

            connection.setAutoCommit(false);             // start a transaction: nothing is saved until commit()
            try {
                if (!Bank.withdraw(connection, from, amount)) {
                    connection.rollback();
                    System.out.println("Transfer cancelled: account " + from + " doesn't exist or doesn't have enough money.");
                } else if (!Bank.deposit(connection, to, amount)) {
                    connection.rollback();               // puts the withdrawn money back
                    System.out.println("Transfer cancelled: account " + to + " doesn't exist.");
                } else {
                    connection.commit();                 // both changes are saved together
                    System.out.printf("Transferred Rs %,.2f from account %d to account %d.%n", amount, from, to);
                }
            } catch (SQLException e) {
                connection.rollback();                   // any database error: undo everything
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
            Bank.printBalances(connection, "After:");
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nInput closed. Nothing was changed.");
        }
    }
}
