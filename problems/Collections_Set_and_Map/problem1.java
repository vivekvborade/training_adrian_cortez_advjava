import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Scanner;
import java.util.Set;

public class UniqueDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter items separated by spaces: ");
        String[] items = sc.nextLine().trim().split("\\s+");

        Set<String> unique = new LinkedHashSet<>();      // keeps the order they were added
        for (String item : items) {
            if (!unique.add(item)) {                     // add() returns false for a duplicate
                System.out.println("Duplicate skipped: " + item);
            }
        }

        System.out.println("Array : " + Arrays.toString(items));
        System.out.println("Unique: " + unique);
    }
}
