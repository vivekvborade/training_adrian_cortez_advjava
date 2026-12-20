import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

public class SortDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter words separated by spaces: ");
        List<String> words = new ArrayList<>(List.of(sc.nextLine().trim().split("\\s+")));

        // ignores capitals; a plain Collections.sort(words) puts "Zebra" before "apple"
        words.sort(String.CASE_INSENSITIVE_ORDER);
        System.out.println("A to Z: " + words);

        words.sort(Collections.reverseOrder(String.CASE_INSENSITIVE_ORDER));
        System.out.println("Z to A: " + words);
    }
}
