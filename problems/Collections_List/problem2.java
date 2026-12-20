import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Scanner;

public class RemoveEvensDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Integer> numbers = readNumbers(sc);
        System.out.println("Before: " + numbers);

        Iterator<Integer> it = numbers.iterator();
        while (it.hasNext()) {
            if (it.next() % 2 == 0) {
                it.remove();         // removes the number next() just returned
            }
        }

        System.out.println("After : " + numbers);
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
