import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class EvenStreamDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Integer> numbers = readNumbers(sc);

        System.out.println("Even numbers:");
        numbers.stream()
                .filter(n -> n % 2 == 0)                 // keeps only the even ones
                .forEach(System.out::println);
    }

    // reads numbers separated by spaces, and asks again if any of them is not a whole number
    static List<Integer> readNumbers(Scanner sc) {
        while (true) {
            System.out.print("Enter whole numbers separated by spaces: ");
            try {
                List<Integer> numbers = new ArrayList<>();
                for (String part : sc.nextLine().trim().split("\\s+")) {
                    numbers.add(Integer.parseInt(part));
                }
                return numbers;
            } catch (NumberFormatException e) {
                System.out.println("Please enter whole numbers only.");
            }
        }
    }
}
