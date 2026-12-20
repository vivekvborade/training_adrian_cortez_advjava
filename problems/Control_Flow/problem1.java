import java.util.NoSuchElementException;
import java.util.Scanner;

// Check whether a number is even or odd, and positive, negative or zero.
public class problem1 {
    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            int number = readInt(sc, "Enter a number: ", Integer.MIN_VALUE, Integer.MAX_VALUE);

            // compare with 0, not 1: in Java, -3 % 2 is -1
            if (number % 2 == 0) {
                System.out.println(number + " is even");
            } else {
                System.out.println(number + " is odd");
            }

            if (number > 0) {
                System.out.println(number + " is positive");
            } else if (number < 0) {
                System.out.println(number + " is negative");
            } else {
                System.out.println(number + " is zero");
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nNo number entered.");
        }
    }

    // keeps asking until the user types a whole number from min to max
    static int readInt(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int number = Integer.parseInt(sc.nextLine().trim());
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // not a whole number: ask again below
            }
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }
}
