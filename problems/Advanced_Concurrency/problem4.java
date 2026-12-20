import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

public class LockDemo {
    public static void main(String[] args) throws InterruptedException {
        SafeList list = new SafeList();

        Runnable task = () -> {
            for (int i = 0; i < 1000; i++) {
                list.add(i);
            }
        };

        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("Expected size: 2000");
        System.out.println("Actual size  : " + list.size());
    }
}

class SafeList {
    private final List<Integer> items = new ArrayList<>();       // not safe to share by itself
    private final ReentrantLock lock = new ReentrantLock();

    void add(int item) {
        lock.lock();                 // waits if another thread has the lock
        try {
            items.add(item);
        } finally {
            lock.unlock();           // always unlock, even if add() throws
        }
    }

    int size() {
        lock.lock();
        try {
            return items.size();
        } finally {
            lock.unlock();
        }
    }
}
