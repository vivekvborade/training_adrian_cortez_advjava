import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.TreeMap;

// The menu: asks the questions, calls the Bank and shows any errors.
public class BankingSystem {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    private final Scanner sc = new Scanner(System.in);
    private final Bank bank = new Bank();

    public static void main(String[] args) {
        new BankingSystem().run();
    }

    void run() {
        System.out.println("BANKING SYSTEM");
        try {
            while (true) {
                System.out.println();
                System.out.println("1) Open account   2) Deposit         3) Withdraw       4) Transfer");
                System.out.println("5) Add interest   6) Mini statement  7) List accounts  8) Exit");
                String choice = readLine("Choose an option: ");
                if (choice.equals("8")) {
                    System.out.println("Goodbye!");
                    return;
                }
                try {
                    handle(choice);
                } catch (InsufficientFundsException | AccountNotFoundException | IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());      // then back to the menu
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
            System.out.println("Input closed. Goodbye!");                // for example Ctrl+Z
        }
    }

    private void handle(String choice) throws InsufficientFundsException, AccountNotFoundException {
        switch (choice) {
            case "1" -> openAccount();
            case "2" -> {
                Account account = bank.find(readNumber("Account number: "));
                account.deposit(readAmount("Amount to deposit: "));
                printBalance(account);
            }
            case "3" -> {
                Account account = bank.find(readNumber("Account number: "));
                account.withdraw(readAmount("Amount to withdraw: "));
                printBalance(account);
            }
            case "4" -> {
                Account from = bank.find(readNumber("From account: "));
                Account to = bank.find(readNumber("To account: "));
                bank.transfer(from.getNumber(), to.getNumber(), readAmount("Amount to transfer: "));
                printBalance(from);
                printBalance(to);
            }
            case "5" -> addInterest();
            case "6" -> printStatement(bank.find(readNumber("Account number: ")));
            case "7" -> listAccounts();
            default -> System.out.println("Please choose a number from 1 to 8.");
        }
    }

    private void openAccount() {
        String type = readLine("Type (savings or current): ").toLowerCase();
        if (!type.equals("savings") && !type.equals("current")) {
            System.out.println("Error: the type must be savings or current.");
            return;
        }
        String owner = readLine("Owner name: ");
        BigDecimal opening = readAmount("Opening deposit: ");
        Account account = type.equals("savings")
                ? bank.openSavings(owner, opening)
                : bank.openCurrent(owner, opening);
        System.out.println("Opened " + account);
    }

    private void addInterest() throws AccountNotFoundException {
        Account account = bank.find(readNumber("Account number: "));
        if (account instanceof SavingsAccount savings) {
            System.out.println("Interest added: " + Money.format(savings.addYearlyInterest()));
            printBalance(savings);
        } else {
            System.out.println("Error: only savings accounts earn interest.");
        }
    }

    private void listAccounts() {
        if (bank.allAccounts().isEmpty()) {
            System.out.println("There are no accounts yet.");
        }
        for (Account account : bank.allAccounts()) {
            System.out.println(account);
        }
    }

    private void printBalance(Account account) {
        System.out.println("Account " + account.getNumber() + " balance: " + Money.format(account.getBalance()));
    }

    private void printStatement(Account account) {
        System.out.println("Mini statement for " + account);
        for (Transaction t : account.lastTransactions()) {
            System.out.println("  " + t);
        }
    }

    // ---------- input ----------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private int readNumber(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private BigDecimal readAmount(String prompt) {
        while (true) {
            try {
                BigDecimal amount = new BigDecimal(readLine(prompt));
                if (amount.signum() <= 0) {
                    System.out.println("The amount must be more than 0.");
                } else if (amount.scale() > 2) {
                    System.out.println("Please use at most 2 decimal places.");
                } else if (amount.compareTo(MAX_AMOUNT) > 0) {
                    System.out.println("The most you can enter is " + Money.format(MAX_AMOUNT) + ".");
                } else {
                    return amount.setScale(2);
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }
}

// Holds all the accounts and finds them by number.
class Bank {
    private final Map<Integer, Account> accounts = new TreeMap<>();
    private int nextNumber = 1001;

    Account openSavings(String owner, BigDecimal opening) {
        return add(new SavingsAccount(nextNumber, owner, opening));
    }

    Account openCurrent(String owner, BigDecimal opening) {
        return add(new CurrentAccount(nextNumber, owner, opening));
    }

    private Account add(Account account) {
        accounts.put(account.getNumber(), account);
        nextNumber++;                // only reached if the account was valid
        return account;
    }

    Account find(int number) throws AccountNotFoundException {
        Account account = accounts.get(number);
        if (account == null) {
            throw new AccountNotFoundException(number);
        }
        return account;
    }

    void transfer(int fromNumber, int toNumber, BigDecimal amount)
            throws AccountNotFoundException, InsufficientFundsException {
        Account from = find(fromNumber);                 // both must exist before any money moves
        Account to = find(toNumber);
        if (from == to) {
            throw new IllegalArgumentException("you can't transfer to the same account");
        }
        from.takeOut(amount, TransactionType.TRANSFER_OUT);      // if this throws, nothing is paid in
        to.putIn(amount, TransactionType.TRANSFER_IN);
    }

    Collection<Account> allAccounts() {
        return accounts.values();
    }
}

abstract class Account {
    private static final int HISTORY_SIZE = 5;

    private final int number;
    private final String owner;
    private BigDecimal balance = new BigDecimal("0.00");
    private final Deque<Transaction> history = new ArrayDeque<>();

    Account(int number, String owner, BigDecimal opening) {
        if (owner.isBlank()) {
            throw new IllegalArgumentException("the owner name can't be empty");
        }
        this.number = number;
        this.owner = owner;
        putIn(opening, TransactionType.OPENING);
    }

    // each account type decides how low its balance can go
    abstract BigDecimal lowestBalance();

    abstract String typeName();

    void deposit(BigDecimal amount) {
        putIn(amount, TransactionType.DEPOSIT);
    }

    void withdraw(BigDecimal amount) throws InsufficientFundsException {
        takeOut(amount, TransactionType.WITHDRAWAL);
    }

    final void putIn(BigDecimal amount, TransactionType type) {
        requirePositive(amount);
        balance = balance.add(amount);
        record(type, amount);
    }

    final void takeOut(BigDecimal amount, TransactionType type) throws InsufficientFundsException {
        requirePositive(amount);
        BigDecimal newBalance = balance.subtract(amount);
        if (newBalance.compareTo(lowestBalance()) < 0) {
            throw new InsufficientFundsException(amount, balance.subtract(lowestBalance()));
        }
        balance = newBalance;
        record(type, amount);
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("the amount must be more than 0");
        }
    }

    private void record(TransactionType type, BigDecimal amount) {
        if (history.size() == HISTORY_SIZE) {
            history.removeFirst();   // drop the oldest, so only the last 5 are kept
        }
        history.addLast(new Transaction(LocalDateTime.now(), type, amount, balance));
    }

    List<Transaction> lastTransactions() {
        return List.copyOf(history); // a copy, so nobody outside can change the history
    }

    int getNumber() {
        return number;
    }

    BigDecimal getBalance() {
        return balance;
    }

    @Override
    public String toString() {
        return number + " " + typeName() + ", " + owner + ", balance " + Money.format(balance);
    }
}

class SavingsAccount extends Account {
    static final BigDecimal MIN_BALANCE = new BigDecimal("1000.00");
    static final BigDecimal INTEREST_RATE = new BigDecimal("0.04");      // 4% a year

    SavingsAccount(int number, String owner, BigDecimal opening) {
        super(number, owner, opening);
        if (opening.compareTo(MIN_BALANCE) < 0) {
            throw new IllegalArgumentException(
                    "a savings account needs at least " + Money.format(MIN_BALANCE) + " to open");
        }
    }

    @Override
    BigDecimal lowestBalance() {
        return MIN_BALANCE;
    }

    @Override
    String typeName() {
        return "Savings";
    }

    BigDecimal addYearlyInterest() {
        BigDecimal interest = getBalance().multiply(INTEREST_RATE).setScale(2, RoundingMode.HALF_UP);
        putIn(interest, TransactionType.INTEREST);
        return interest;
    }
}

class CurrentAccount extends Account {
    static final BigDecimal OVERDRAFT_LIMIT = new BigDecimal("50000.00");

    CurrentAccount(int number, String owner, BigDecimal opening) {
        super(number, owner, opening);
    }

    @Override
    BigDecimal lowestBalance() {
        return OVERDRAFT_LIMIT.negate();                 // the balance can go down to -50,000
    }

    @Override
    String typeName() {
        return "Current";
    }
}

enum TransactionType {
    OPENING, DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT, INTEREST
}

// a record is immutable: a transaction can't be changed after it's made
record Transaction(LocalDateTime time, TransactionType type, BigDecimal amount, BigDecimal balanceAfter) {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String toString() {
        return String.format("%s  %-12s %18s   balance %18s",
                time.format(FORMAT), type, Money.format(amount), Money.format(balanceAfter));
    }
}

class InsufficientFundsException extends Exception {
    InsufficientFundsException(BigDecimal requested, BigDecimal available) {
        super("insufficient funds: you asked for " + Money.format(requested)
                + " but can take out at most " + Money.format(available));
    }
}

class AccountNotFoundException extends Exception {
    AccountNotFoundException(int number) {
        super("there is no account with number " + number);
    }
}

final class Money {
    private Money() {
    }

    static String format(BigDecimal amount) {
        return String.format("Rs %,.2f", amount);        // "Rs" because some consoles can't show the rupee sign
    }
}
