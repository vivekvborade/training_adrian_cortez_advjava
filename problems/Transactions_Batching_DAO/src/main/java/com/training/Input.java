package com.training;

import java.util.Scanner;

// Small helpers that keep asking until the input is valid.
final class Input {
    private Input() {
    }

    static String readText(Scanner sc, String prompt, int maxLength) {
        while (true) {
            System.out.print(prompt);
            String text = sc.nextLine().trim();
            if (!text.isEmpty() && text.length() <= maxLength) {
                return text;
            }
            System.out.println("  Please enter 1 to " + maxLength + " characters.");
        }
    }

    // a simple check: something@something.something, with no spaces
    static String readEmail(Scanner sc, String prompt) {
        while (true) {
            String email = readText(sc, prompt, 100).toLowerCase();
            if (email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                return email;
            }
            System.out.println("  Please enter an email like name@example.com.");
        }
    }

    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a whole number.");
            }
        }
    }

    // a positive amount with at most 2 decimal places; Enter gives the default
    static java.math.BigDecimal readAmount(Scanner sc, String prompt, java.math.BigDecimal defaultAmount) {
        while (true) {
            System.out.print(prompt);
            String text = sc.nextLine().trim();
            if (text.isEmpty()) {
                return defaultAmount;
            }
            try {
                java.math.BigDecimal amount = new java.math.BigDecimal(text);
                if (amount.signum() > 0 && amount.scale() <= 2 && amount.compareTo(new java.math.BigDecimal("1000000")) <= 0) {
                    return amount;
                }
            } catch (NumberFormatException e) {
                // not a number: ask again below
            }
            System.out.println("  Please enter an amount from 0.01 to 1,000,000, like 500 or 99.50.");
        }
    }
}
