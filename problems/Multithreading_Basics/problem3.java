import java.util.Scanner;

public class JoinDemo {
    public static void main(String[] args) throws InterruptedException {
        Scanner sc = new Scanner(System.in);
        int steps = readPositive(sc, "How many steps should the worker do? ");

        Thread worker = new Thread(() -> {
            for (int i = 1; i <= steps; i++) {
                System.out.println("Worker: step " + i);
                try {
                    Thread.sleep(300);
                } catch (InterruptedException e) {
                    return;
                }
            }
        });

        worker.start();
        System.out.println("Main: waiting for the worker...");
        worker.join();               // main stops here until the worker has finished
        System.out.println("Main: the worker is done.");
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
