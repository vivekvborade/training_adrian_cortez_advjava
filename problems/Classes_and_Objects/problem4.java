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
        System.out.println("Withdrew " + amount + " -> balance " + balance);
    }

    double getBalance() {
        return balance;
    }
}

public class BankDemo {
    public static void main(String[] args) {
        BankAccount acc = new BankAccount("Adrian", 100);
        acc.deposit(50);
        acc.deposit(-20);
        acc.withdraw(30);
        acc.withdraw(-10);
        acc.withdraw(500);
        System.out.println("Final balance: " + acc.getBalance());
    }
}