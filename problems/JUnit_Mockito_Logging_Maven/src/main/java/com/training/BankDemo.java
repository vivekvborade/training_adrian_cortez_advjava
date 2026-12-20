package com.training;

import java.util.Scanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// 21.5: an earlier program with SLF4J logging instead of System.out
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

// the BankAccount from Classes_and_Objects/problem4, with logging instead of System.out
class BankAccount {
    private static final Logger log = LoggerFactory.getLogger(BankAccount.class);

    private final String owner;
    private double balance;

    public BankAccount(String owner, double openingBalance) {
        this.owner = owner;
        this.balance = Math.max(0, openingBalance);
        log.info("Account created for {} with balance {}", owner, balance);      // {} = filled in
    }

    public void deposit(double amount) {
        if (amount <= 0) {
            log.warn("Rejected deposit: amount must be positive ({})", amount);
            return;
        }
        balance += amount;
        log.info("{} deposited {}, balance {}", owner, amount, balance);
    }

    public void withdraw(double amount) {
        if (amount <= 0) {
            log.warn("Rejected withdrawal: amount must be positive ({})", amount);
            return;
        }
        if (amount > balance) {
            log.warn("Rejected withdrawal: insufficient funds ({})", amount);
            return;
        }
        balance -= amount;
        log.info("{} withdrew {}, balance {}", owner, amount, balance);
    }

    public double getBalance() {
        return balance;
    }
}
