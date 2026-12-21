package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.NoSuchElementException;
import java.util.Scanner;

// A small menu for trying transfers by hand
public class BankApp {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try {
            Db db = Db.fromProperties();
            try (Connection connection = db.connect()) {
                Bank.createTables(connection);
                addStarterAccounts(connection);
            }
            TransferService service = new TransferService(db::connect);

            while (true) {
                System.out.println();
                System.out.println("1) Show accounts  2) Transfer  3) Show audit log  4) Exit");
                switch (ask(sc, "Choose an option: ")) {
                    case "1" -> showAccounts(db);
                    case "2" -> transfer(sc, service);
                    case "3" -> showAudit(db);
                    case "4" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Please choose 1 to 4.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nInput closed. Goodbye!");
        }
    }

    private static void transfer(Scanner sc, TransferService service) throws SQLException {
        try {
            int from = Integer.parseInt(ask(sc, "From account id: "));
            int to = Integer.parseInt(ask(sc, "To account id: "));
            BigDecimal amount = new BigDecimal(ask(sc, "Amount: "));
            boolean audited = service.transfer(from, to, amount);
            System.out.printf("Transferred Rs %,.2f from account %d to account %d.%s%n", amount, from, to,
                    audited ? "" : " (The audit row could not be saved.)");
        } catch (NumberFormatException e) {
            System.out.println("Please enter whole numbers for the ids and a number for the amount. Nothing was changed.");
        } catch (TransferException e) {
            System.out.println("Transfer cancelled: " + e.getMessage() + ". Nothing was changed.");
        }
    }

    private static void addStarterAccounts(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM bank_account")) {
            rows.next();
            if (rows.getInt(1) == 0) {
                statement.executeUpdate(
                        "INSERT INTO bank_account (owner, balance) VALUES ('Ravi', 5000), ('Priya', 3000), ('Kiran', 0)");
            }
        }
    }

    private static void showAccounts(Db db) throws SQLException {
        try (Connection connection = db.connect();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id, owner, balance FROM bank_account ORDER BY id")) {
            while (rows.next()) {
                System.out.printf("  %d  %-10s Rs %,12.2f%n", rows.getInt(1), rows.getString(2), rows.getBigDecimal(3));
            }
        }
    }

    private static void showAudit(Db db) throws SQLException {
        try (Connection connection = db.connect();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT id, from_account, to_account, amount, created_at FROM transfer_audit ORDER BY id")) {
            boolean any = false;
            while (rows.next()) {
                any = true;
                System.out.printf("  #%d  %d -> %d  Rs %,.2f  at %s%n", rows.getInt(1), rows.getInt(2), rows.getInt(3),
                        rows.getBigDecimal(4), rows.getTimestamp(5).toLocalDateTime().withNano(0));
            }
            if (!any) {
                System.out.println("  No transfers yet.");
            }
        }
    }

    private static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }
}
