import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class SplitSumDemo {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int start = 1; start <= 100; start += 25) { // 1-25, 26-50, 51-75, 76-100
            int from = start;
            int to = start + 24;
            tasks.add(() -> sumRange(from, to));
        }

        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            int total = 0;
            for (Future<Integer> part : pool.invokeAll(tasks)) {     // runs all, waits for all
                System.out.println("Part : " + part.get());
                total += part.get();
            }
            System.out.println("Total: " + total);
        }
    }

    static int sumRange(int from, int to) {
        int sum = 0;
        for (int n = from; n <= to; n++) {
            sum += n;
        }
        return sum;
    }
}
