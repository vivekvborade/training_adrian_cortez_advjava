import java.util.NoSuchElementException;
import java.util.Scanner;

// Print a right-angled triangle of * with n rows.
public class problem5 {
    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            int rows = readInt(sc, "How many rows? ", 1, 50);

            for (int row = 1; row <= rows; row++) {
                for (int star = 1; star <= row; star++) {        // row 1 has 1 star, row 2 has 2...
                    System.out.print("*");
                }
                System.out.println();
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
