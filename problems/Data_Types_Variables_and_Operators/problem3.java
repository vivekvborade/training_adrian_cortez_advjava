import java.util.*;

class SimpleInterest {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("Principal: ");
        double principal = sc.nextDouble();
        System.out.print("Rate (% per year): ");
        double rate = sc.nextDouble();
        System.out.print("Years: ");
        double years = sc.nextDouble();

        double interest = principal * rate * years / 100;   // SI = P x R x T / 100
        double total = principal + interest;

        System.out.printf("Simple interest = %,.2f%n", interest);
        System.out.printf("Total amount    = %,.2f%n", total);
        sc.close();
    }
}