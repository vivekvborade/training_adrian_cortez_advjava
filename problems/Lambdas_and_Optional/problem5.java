import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class OptionalDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<String> names = List.of("Adrian", "Maria", "Sara", "Leo");

        System.out.println("Names: " + names);
        System.out.print("Search for: ");
        Optional<String> result = findName(names, sc.nextLine().trim());

        System.out.println(result.orElse("Not found"));  // the name, or this if it's empty
    }

    static Optional<String> findName(List<String> names, String search) {
        for (String name : names) {
            if (name.equalsIgnoreCase(search)) {
                return Optional.of(name);                // a box with the name inside
            }
        }
        return Optional.empty();                         // an empty box, instead of null
    }
}
