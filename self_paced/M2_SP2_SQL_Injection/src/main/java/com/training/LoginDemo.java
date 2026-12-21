package com.training;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

// SP2: SQL Injection - break it, then fix it
public class LoginDemo {
    // the attacks the demo tries; none of them contains a real password
    static final String[][] ATTACKS = {
            {"admin", "' OR '1'='1", "password ' OR '1'='1"},
            {"admin'--", "anything", "username admin'-- (turns the password check into a comment)"},
            {"' OR 1=1 LIMIT 1 OFFSET 1--", "x", "log in as the second user in the table"},
    };

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try (Connection connection = Db.fromProperties().connect()) {
            System.out.println("Setting up the practice users (hashing takes a moment)...");
            UserTables.setUp(connection);
            System.out.println("Practice accounts: admin / Adm1n!Secret, alice / wonderland42, bob / builder#99");

            while (true) {
                System.out.println();
                System.out.println("1) Log in (BROKEN)  2) Log in (FIXED)  3) Run the attacks on both  4) Exit");
                System.out.print("Choose an option: ");
                switch (sc.nextLine().trim()) {
                    case "1" -> {
                        String username = ask(sc, "Username: ");
                        String password = ask(sc, "Password: ");
                        show(loginQuietlyOnError(connection, username, password));
                    }
                    case "2" -> {
                        String username = ask(sc, "Username: ");
                        char[] password = askPassword(sc);
                        show(SecureLogin.login(connection, username, password));
                    }
                    case "3" -> runAttacks(connection);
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

    static void runAttacks(Connection connection) throws SQLException {
        for (String[] attack : ATTACKS) {
            System.out.println();
            System.out.println("ATTACK: " + attack[2]);
            System.out.println("  Broken login:");
            Optional<String> broken = loginQuietlyOnError(connection, attack[0], attack[1]);
            System.out.println("    " + (broken.isPresent() ? "LOGGED IN as " + broken.get() + " without the password!" : "refused"));
            System.out.println("  Fixed login:");
            Optional<String> fixed = SecureLogin.login(connection, attack[0], attack[1].toCharArray());
            System.out.println("    " + (fixed.isPresent() ? "LOGGED IN as " + fixed.get() + " (this should not happen)" : "refused"));
        }
    }

    private static Optional<String> loginQuietlyOnError(Connection connection, String user, String password) throws SQLException {
        try {
            return InsecureLogin.login(connection, user, password);
        } catch (SQLException e) {
            // a broken SQL string is also a sign of injection: the input changed the SQL (try O'Brien)
            System.out.println("    the database rejected the SQL: " + e.getMessage().lines().findFirst().orElse(""));
            return Optional.empty();
        }
    }

    private static void show(Optional<String> result) {
        System.out.println(result.map(name -> "Logged in as " + name + ".").orElse("Wrong username or password."));
    }

    private static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine();                            // not trimmed: the attacks depend on exact characters
    }

    // Note: the password is visible while typing here. A real app would use System.console().readPassword().
    private static char[] askPassword(Scanner sc) {
        return ask(sc, "Password: ").toCharArray();
    }
}
