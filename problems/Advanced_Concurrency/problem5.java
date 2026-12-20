import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class VirtualThreadsDemo {
    public static void main(String[] args) {
        AtomicInteger finished = new AtomicInteger(0);
        long start = System.currentTimeMillis();

        // makes one new virtual thread for each task
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1000; i++) {
                pool.submit(() -> {
                    Thread.sleep(1000);                  // each task sleeps for 1 second
                    return finished.incrementAndGet();
                });
            }
        }                            // waits here for all 1,000 tasks

        long time = System.currentTimeMillis() - start;
        System.out.println("Tasks finished: " + finished.get());
        System.out.println("Total time    : " + time + " ms");
    }
}
