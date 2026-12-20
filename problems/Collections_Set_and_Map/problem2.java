import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class CommonDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        List<String> first = readItems(sc, "First list, separated by spaces: ");
        List<String> second = readItems(sc, "Second list, separated by spaces: ");

        List<String> common = new ArrayList<>(first);    // copy, because retainAll changes the list
        common.retainAll(second);                        // keeps only items also in second

        System.out.println("First : " + first);
        System.out.println("Second: " + second);
        System.out.println("Common: " + common);
    }

    static List<String> readItems(Scanner sc, String prompt) {
        System.out.print(prompt);
        return List.of(sc.nextLine().trim().split("\\s+"));
    }
}
