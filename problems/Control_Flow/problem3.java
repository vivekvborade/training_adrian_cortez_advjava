import java.util.NoSuchElementException;
import java.util.Scanner;

// Print the multiplication table of any number up to 10.
public class problem3 {
    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            int number = readInt(sc, "Enter a number: ", Integer.MIN_VALUE, Integer.MAX_VALUE);

            for (int i = 1; i <= 10; i++) {
                // (long): a very big number times 10 doesn't fit in an int
                System.out.println(number + " x " + i + " = " + (long) number * i);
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
