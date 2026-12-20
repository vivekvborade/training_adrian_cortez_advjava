package com.training;

import java.util.Scanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BankDemo {
    private static final Logger log = LoggerFactory.getLogger(BankDemo.class);

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String owner = readLine(sc, "Account owner name: ");
        BankAccount account = new BankAccount(owner, readDouble(sc, "Opening balance: "));

        while (true) {
            String choice = readLine(sc, "1) Deposit  2) Withdraw  3) Check balance  4) Exit: ");
            switch (choice) {
                case "1" -> account.deposit(readDouble(sc, "Amount to deposit: "));
                case "2" -> account.withdraw(readDouble(sc, "Amount to withdraw: "));
                case "3" -> log.info("Balance: {}", account.getBalance());
                case "4" -> {
                    log.info("Final balance: {}", account.getBalance());
                    return;
                }
                default -> log.warn("Invalid menu choice: {}", choice);
            }
        }
    }

    // questions for the user stay as System.out: they are part of the screen, not a log
    static String readLine(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    static double readDouble(Scanner sc, String prompt) {
        while (true) {
            String text = readLine(sc, prompt);
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException e) {
                log.warn("Not a number: {}", text);
            }
        }
    }
}
