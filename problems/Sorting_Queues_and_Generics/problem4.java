import java.util.Scanner;

public class GenericMethodDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter words separated by spaces: ");
        String[] words = sc.nextLine().trim().split("\\s+");
        Integer[] numbers = { 1, 2, 3 };                 // Integer, because T can't be an int
        Double[] prices = { 9.99, 19.5 };

        printArray(words);                               // T is String
        printArray(numbers);                             // T is Integer
        printArray(prices);                              // T is Double
    }

    static <T> void printArray(T[] array) {              // <T> declares the type parameter
        for (T item : array) {
            System.out.print(item + " ");
        }
        System.out.println();
    }
}
