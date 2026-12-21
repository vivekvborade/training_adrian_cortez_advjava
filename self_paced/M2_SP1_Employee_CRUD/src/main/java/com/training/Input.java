package com.training;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Scanner;

// Asks again until the input is valid. "current" is shown when updating; Enter keeps it.
final class Input {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final BigDecimal MAX_SALARY = new BigDecimal("9999999999.99");   // fits NUMERIC(12,2)

    private final Scanner sc;

    Input(Scanner sc) {
        this.sc = sc;
    }

    String line(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private String ask(String label, Object current) {
        return line(current == null ? label + ": " : label + " [" + current + "]: ");
    }

    int id(String prompt) {
        while (true) {
            try {
                int id = Integer.parseInt(line(prompt));
                if (id > 0) {
                    return id;
                }
            } catch (NumberFormatException e) {
                // ask again below
            }
            System.out.println("  Please enter a whole number above 0.");
        }
    }

    String text(String label, String current, int maxLength) {
        while (true) {
            String text = ask(label, current).replaceAll("\\s+", " ");
            if (text.isEmpty() && current != null) {
                return current;
            }
            if (!text.isEmpty() && text.length() <= maxLength) {
                return text;
            }
            System.out.println("  Please enter 1 to " + maxLength + " characters.");
        }
    }

    String email(String current) {
        while (true) {
            String email = text("Email", current, 100).toLowerCase();
            if (email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                return email;
            }
            System.out.println("  Please enter an email like name@example.com.");
            current = null;                               // the old value was fine; this new one isn't
        }
    }

    BigDecimal salary(BigDecimal current) {
        while (true) {
            String text = ask("Salary", current == null ? null : current.toPlainString()).replace(",", "");
            if (text.isEmpty() && current != null) {
                return current;
            }
            try {
                BigDecimal salary = new BigDecimal(text);
                if (salary.signum() >= 0 && salary.scale() <= 2 && salary.compareTo(MAX_SALARY) <= 0) {
                    return salary.setScale(2);
                }
            } catch (NumberFormatException e) {
                // ask again below
            }
            System.out.println("  Please enter an amount from 0 to 9,999,999,999.99, like 45000 or 45000.50.");
        }
    }

    LocalDate joiningDate(LocalDate current) {
        while (true) {
            String text = ask("Joining date (YYYY-MM-DD, or Enter for today)", current);
            if (text.isEmpty()) {
                return current != null ? current : LocalDate.now();
            }
            try {
                LocalDate date = LocalDate.parse(text, DATE);
                if (!date.isAfter(LocalDate.now()) && date.getYear() >= 1950) {
                    return date;
                }
                System.out.println("  The date must be between 1950 and today.");
            } catch (DateTimeParseException e) {
                System.out.println("  Please enter a real date, like 2024-03-15.");
            }
        }
    }

    boolean yes(String prompt) {
        return line(prompt).equalsIgnoreCase("y");
    }
}
