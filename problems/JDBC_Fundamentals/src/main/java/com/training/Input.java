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
}
