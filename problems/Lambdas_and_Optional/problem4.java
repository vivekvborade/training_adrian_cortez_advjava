import java.util.List;
import java.util.Scanner;

public class MethodReferenceDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter items separated by spaces: ");
        List<String> items = List.of(sc.nextLine().trim().split("\\s+"));

        items.forEach(System.out::println);              // same as item -> System.out.println(item)
    }
}
