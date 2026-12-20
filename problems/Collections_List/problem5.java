import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Scanner;

public class RemoveDuplicatesDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter items separated by spaces: ");
        List<String> items = new ArrayList<>(List.of(sc.nextLine().trim().split("\\s+")));
        System.out.println("Before: " + items);

        // a Set rejects duplicates, and LinkedHashSet remembers the order they were added
        List<String> unique = new ArrayList<>(new LinkedHashSet<>(items));
        System.out.println("After : " + unique);
    }
}
