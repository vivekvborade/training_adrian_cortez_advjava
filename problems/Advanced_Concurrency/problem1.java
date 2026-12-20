import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

public class CombineDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int a = readInt(sc, "First value: ");
        int b = readInt(sc, "Second value: ");

        long start = System.currentTimeMillis();

        CompletableFuture<Integer> first = CompletableFuture.supplyAsync(() -> fetch(a));
        CompletableFuture<Integer> second = CompletableFuture.supplyAsync(() -> fetch(b));

        // runs when both values are ready
        CompletableFuture<Integer> total = first.thenCombine(second, (x, y) -> x + y);

        System.out.println("Total: " + total.join());    // join() waits for the result
        System.out.println("Took about " + (System.currentTimeMillis() - start) + " ms");
    }

    // pretends to get the value from a slow server
    static int fetch(int value) {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return value;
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
