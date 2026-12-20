package com.training;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// 21.5: the BankAccount from Classes_and_Objects/problem4, with logging instead of System.out
public class BankAccount {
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
