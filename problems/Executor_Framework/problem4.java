import java.util.Scanner;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class ProducerConsumerDemo {
    private static final int DONE = -1;                  // tells the consumer to stop

    public static void main(String[] args) throws InterruptedException {
        Scanner sc = new Scanner(System.in);
        int items = readPositive(sc, "How many items to produce? ");

        BlockingQueue<Integer> queue = new ArrayBlockingQueue<>(2);  // holds 2 at most

        Thread producer = new Thread(() -> produce(queue, items));
        Thread consumer = new Thread(() -> consume(queue));
        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
        System.out.println("All items consumed.");
    }

    static void produce(BlockingQueue<Integer> queue, int items) {
        try {
            for (int i = 1; i <= items; i++) {
                System.out.println("Producing " + i);
                queue.put(i);        // waits if the queue is full
            }
            queue.put(DONE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static void consume(BlockingQueue<Integer> queue) {
        try {
            int item = queue.take(); // waits if the queue is empty
            while (item != DONE) {
                System.out.println("          Consumed " + item);
                Thread.sleep(200);   // slower than the producer, so the queue fills up
                item = queue.take();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // keeps asking until the user types a whole number above 0
    static int readPositive(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int n = Integer.parseInt(sc.nextLine().trim());
                if (n > 0) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // not a number: fall through to the message below
            }
            System.out.println("Please enter a whole number above 0.");
        }
    }
}
