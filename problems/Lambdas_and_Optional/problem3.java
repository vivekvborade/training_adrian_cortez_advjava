import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class SortByLengthDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter words separated by spaces: ");
        List<String> words = new ArrayList<>(List.of(sc.nextLine().trim().split("\\s+")));

        words.sort((a, b) -> Integer.compare(a.length(), b.length()));
        System.out.println("Shortest first: " + words);
    }
}
