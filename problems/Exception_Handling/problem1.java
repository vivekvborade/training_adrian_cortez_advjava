import java.util.Scanner;

public class DivideDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        int a = readInt(sc, "First number: ");
        int b = readInt(sc, "Second number: ");

        try {
            int result = a / b;                          // throws if b is 0
            System.out.println(a + " / " + b + " = " + result);
        } catch (ArithmeticException e) {
            System.out.println("Cannot divide by zero (" + e.getMessage() + ")");
        } finally {
            System.out.println("Done.");                 // runs either way
        }
    }

    // keeps asking until the user types a whole number
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}
