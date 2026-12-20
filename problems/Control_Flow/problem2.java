import java.util.NoSuchElementException;
import java.util.Scanner;

// Print the day name for a number 1-7 using a switch expression.
public class problem2 {
    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            int number = readInt(sc, "Enter a day number (1 = Monday, 7 = Sunday): ", 1, 7);
            System.out.println("Day " + number + " is " + dayName(number));
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nNo number entered.");
        }
    }

    // a switch expression gives back a value, and the arrows mean no break is needed
    static String dayName(int number) {
        return switch (number) {
            case 1 -> "Monday";
            case 2 -> "Tuesday";
            case 3 -> "Wednesday";
            case 4 -> "Thursday";
            case 5 -> "Friday";
            case 6 -> "Saturday";
            case 7 -> "Sunday";
            default -> throw new IllegalArgumentException("not a day number: " + number);
        };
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
