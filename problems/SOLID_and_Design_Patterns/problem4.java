import java.util.Scanner;

public class StrategyDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        double amount = readPositive(sc, "Amount to pay: ");

        PaymentStrategy strategy = choosePayment(sc);
        Checkout checkout = new Checkout(strategy);
        checkout.pay(amount);
    }

    static PaymentStrategy choosePayment(Scanner sc) {
        while (true) {
            System.out.print("Pay by card or upi? ");
            switch (sc.nextLine().trim().toLowerCase()) {
                case "card" -> {
                    System.out.print("Last 4 digits (make them up): ");
                    return new CardPayment(sc.nextLine().trim());
                }
                case "upi" -> {
                    System.out.print("UPI ID (like name@bank): ");
                    return new UpiPayment(sc.nextLine().trim());
                }
                default -> System.out.println("Please type card or upi.");
            }
        }
    }

    // keeps asking until the user types a number above 0
    static double readPositive(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double n = Double.parseDouble(sc.nextLine().trim());
                if (n > 0) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // not a number: fall through to the message below
            }
            System.out.println("Please enter a number above 0.");
        }
    }
}

interface PaymentStrategy {
    void pay(double amount);
}

class CardPayment implements PaymentStrategy {
    private final String lastFour;

    CardPayment(String lastFour) {
        this.lastFour = lastFour;
    }

    @Override
    public void pay(double amount) {
        System.out.printf("Paid %.2f with card ending in %s%n", amount, lastFour);
    }
}

class UpiPayment implements PaymentStrategy {
    private final String upiId;

    UpiPayment(String upiId) {
        this.upiId = upiId;
    }

    @Override
    public void pay(double amount) {
        System.out.printf("Paid %.2f with UPI ID %s%n", amount, upiId);
    }
}

class Checkout {
    private final PaymentStrategy strategy;

    Checkout(PaymentStrategy strategy) {
        this.strategy = strategy;
    }

    void pay(double amount) {        // doesn't know or care which payment type it has
        strategy.pay(amount);
    }
}
