import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

public class ExceptionallyDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter a number (or abc to cause an error): ");
        String text = sc.nextLine().trim();

        CompletableFuture<Integer> future = CompletableFuture
                .supplyAsync(() -> Integer.parseInt(text))       // may throw in another thread
                .exceptionally(e -> {                            // runs only if it failed
                    System.out.println("Problem: " + e.getCause());
                    return 0;                                    // used instead of a result
                });

        System.out.println("Result: " + future.join());
    }
}
