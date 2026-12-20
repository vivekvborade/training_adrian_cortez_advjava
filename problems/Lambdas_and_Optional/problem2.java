import java.util.Scanner;
import java.util.function.Predicate;

public class PredicateDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        Predicate<Integer> isEven = n -> n % 2 == 0;     // takes an Integer, returns a boolean

        int number = readInt(sc, "Enter a whole number: ");
        if (isEven.test(number)) {
            System.out.println(number + " is even");
        } else {
            System.out.println(number + " is odd");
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
