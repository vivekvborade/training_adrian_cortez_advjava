import java.util.List;
import java.util.Scanner;

public class UppercaseDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter names separated by commas: ");
        List<String> names = List.of(sc.nextLine().trim().split("\\s*,\\s*"));

        List<String> upper = names.stream()
                .map(String::toUpperCase)                // changes each name into a new one
                .toList();

        System.out.println("Before: " + names);          // the original list is unchanged
        System.out.println("After : " + upper);
    }
}
