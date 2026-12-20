import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class NamesDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<String> names = new ArrayList<>();

        for (int i = 1; i <= 5; i++) {
            System.out.print("Name " + i + ": ");
            names.add(sc.nextLine().trim());
        }

        System.out.println("Whole list: " + names);
        for (String name : names) {
            System.out.println("- " + name);
        }
    }
}
