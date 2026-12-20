import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class SumDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Integer> numbers = readNumbers(sc);

        int sum = numbers.stream()
                .reduce(0, (total, n) -> total + n);     // starts at 0, then adds each number

        System.out.println("Sum: " + sum);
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
