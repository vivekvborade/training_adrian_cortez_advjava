import java.util.Scanner;

public class Calculator {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter first number: ");
        int a = sc.nextInt();
        System.out.print("Enter second number: ");
        int b = sc.nextInt();

        System.out.println("Sum        = " + (a + b));
        System.out.println("Difference = " + (a - b));
        System.out.println("Product    = " + (a * b));
        if (b != 0) {
            // cast to double so 7 / 2 gives 3.5, not 3
            System.out.printf("Quotient   = %.2f%n", (double) a / b);
            System.out.println("Remainder  = " + (a % b));
        } else {
            System.out.println("Cannot divide by zero");
        }
        sc.close();
    }
}