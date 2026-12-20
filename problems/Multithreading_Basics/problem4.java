public class CounterRaceDemo {
    public static void main(String[] args) throws InterruptedException {
        Counter counter = new Counter();

        runTwoThreads(() -> counter.incrementUnsafe());
        System.out.println("Expected            : 2000");
        System.out.println("Without synchronized: " + counter.getCount());

        counter.reset();
        runTwoThreads(() -> counter.incrementSafe());
        System.out.println("With synchronized   : " + counter.getCount());
    }

    // runs the action 1,000 times in each of two threads, then waits for both
    static void runTwoThreads(Runnable action) throws InterruptedException {
        Runnable task = () -> {
            for (int i = 0; i < 1000; i++) {
                action.run();
            }
        };
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }
}

class Counter {
    private int count = 0;

    // count++ is really these steps: read, add 1, write back
    void incrementUnsafe() {
        int value = count;           // both threads can read the same value...
        Thread.yield();              // (lets the other thread in, so the bug is easy to see)
        count = value + 1;           // ...and then one update is lost
    }

    // the same steps, but only one thread at a time can be in here
    synchronized void incrementSafe() {
        int value = count;
        Thread.yield();
        count = value + 1;
    }

    int getCount() {
        return count;
    }

    void reset() {
        count = 0;
    }
}
