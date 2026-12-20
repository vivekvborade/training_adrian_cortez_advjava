import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ThreadPoolDemo {
    public static void main(String[] args) {
        // leaving the try block shuts the pool down after all its tasks have finished
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            for (int i = 1; i <= 5; i++) {
                int taskId = i;      // a lambda can't use i, because i changes
                pool.submit(() -> runTask(taskId));
            }
        }
        System.out.println("All tasks finished.");
    }

    static void runTask(int taskId) {
        System.out.println("Task " + taskId + " on " + Thread.currentThread().getName());
        try {
            Thread.sleep(300);       // pretend to work
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();          // remember that we were asked to stop
        }
    }
}
