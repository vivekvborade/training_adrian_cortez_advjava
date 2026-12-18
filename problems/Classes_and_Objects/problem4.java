import java.util.*;

public class BankDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Account owner name: ");
        String owner = sc.nextLine().trim();
        double opening = readDouble(sc, "Opening balance: ");

        BankAccount acc = new BankAccount(owner, opening);
        System.out.println("Account created for " + owner + " with balance " + acc.getBalance());

        while (true) {
            System.out.println();
            System.out.println("1) Deposit   2) Withdraw   3) Check balance   4) Exit");
            String choice = readLine(sc, "Choose an option: ");

            switch (choice) {
                case "1" -> acc.deposit(readDouble(sc, "Amount to deposit: "));
                case "2" -> acc.withdraw(readDouble(sc, "Amount to withdraw: "));
                case "3" -> System.out.println("Balance: " + acc.getBalance());
                case "4" -> {
                    System.out.println("Final balance: " + acc.getBalance());
                    System.out.println("Goodbye!");
                    sc.close();
                    return;
                }
                default -> System.out.println("Please choose 1, 2, 3 or 4.");
            }
        }
    }

    static String readLine(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    // reads a whole line and turns it into a number, asking again if it isn't one
    // (negative numbers are allowed here so BankAccount can show its own rejection)
    static double readDouble(Scanner sc, String prompt) {
        while (true) {
            String line = readLine(sc, prompt);
            try {
                return Double.parseDouble(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }
}

class BankAccount {
    private String owner;
    private double balance;     // private: only changed through deposit/withdraw

    BankAccount(String owner, double openingBalance) {
        this.owner = owner;
        this.balance = Math.max(0, openingBalance);
    }

    void deposit(double amount) {
        if (amount <= 0) {
            System.out.println("Rejected deposit: amount must be positive (" + amount + ")");
            return;
        }
        balance += amount;
        System.out.println("Deposited " + amount + " -> balance " + balance);
    }

    void withdraw(double amount) {
        if (amount <= 0) {
            System.out.println("Rejected withdrawal: amount must be positive (" + amount + ")");
            return;
        }
        if (amount > balance) {
            System.out.println("Rejected withdrawal: insufficient funds (" + amount + ")");
            return;
        }
        balance -= amount;
        System.out.println("Withdrew 
" + amount + " -> balance " + balance);
    }

    double getBalance() {
        return balance;
    }
}