import java.util.Scanner;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class CallableDemo {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        Scanner sc = new Scanner(System.in);
        int number = readInt(sc, "Enter a whole number: ");

        Callable<Long> square = () -> (long) number * number;    // returns a value, unlike Runnable

        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<Long> future = pool.submit(square);   // returns at once
            long result = future.get();                  // waits here until the answer is ready
            System.out.println(number + " squared = " + result);
        }
    }

    // keeps asking until the user types a whole number
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}
