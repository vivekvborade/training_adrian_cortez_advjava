public class TwoThreadsDemo {
    public static void main(String[] args) {
        Thread a = new NumberThread("Thread A");
        Thread b = new NumberThread("Thread B");

        a.start();                   // start() runs run() in a new thread
        b.start();                   // both now run at the same time
    }
}

class NumberThread extends Thread {
    NumberThread(String name) {
        super(name);
    }

    @Override
    public void run() {
        for (int i = 1; i <= 5; i++) {
            System.out.println(getName() + ": " + i);
            try {
                Thread.sleep(500);   // pause this thread for 500 ms
            } catch (InterruptedException e) {
                return;              // asked to stop early
            }
        }
    }
}
