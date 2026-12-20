import java.util.NoSuchElementException;
import java.util.Scanner;

// Check whether a number is prime.
public class problem4 {
    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            int number = readInt(sc, "Enter a number: ", Integer.MIN_VALUE, Integer.MAX_VALUE);
            System.out.println(number + (isPrime(number) ? " is prime" : " is not prime"));
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nNo number entered.");
        }
    }

    static boolean isPrime(int number) {
        if (number < 2) {
            return false;                                // 0, 1 and negative numbers are not prime
        }
        // Stop at the square root: if number = a x b, one of them is no bigger than the root.
        // i is a long so that i * i can't overflow.
        for (long i = 2; i * i <= number; i++) {
            if (number % i == 0) {
                return false;
            }
        }
        return true;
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
