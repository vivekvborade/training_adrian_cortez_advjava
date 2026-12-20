import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.stream.Collectors;

public class GroupByLengthDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter words separated by spaces: ");
        List<String> words = List.of(sc.nextLine().trim().split("\\s+"));

        Map<Integer, List<String>> groups = words.stream()
                .collect(Collectors.groupingBy(String::length));   // key = length, value = words

        groups.forEach((length, group) -> System.out.println(length + " letters: " + group));
    }
}
