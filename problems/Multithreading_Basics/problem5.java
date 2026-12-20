import java.util.Scanner;

public class EvenOddDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int max = readPositive(sc, "Print numbers from 1 to: ");

        Printer printer = new Printer(max);
        new Thread(() -> printer.printFrom(1), "Odd ").start();      // 1, 3, 5...
        new Thread(() -> printer.printFrom(2), "Even").start();      // 2, 4, 6...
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

class Printer {
    private final int max;
    private int next = 1;            // the number whose turn it is

    Printer(int max) {
        this.max = max;
    }

    synchronized void printFrom(int start) {
        for (int n = start; n <= max; n += 2) {
            while (next != n) {      // not our turn yet
                try {
                    wait();          // releases the lock and sleeps until notified
                } catch (InterruptedException e) {
                    return;
                }
            }
            System.out.println(Thread.currentThread().getName() + ": " + n);
            next++;
            notify();                // wakes the other thread
        }
    }
}
