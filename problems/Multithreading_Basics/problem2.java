import java.util.Scanner;

public class LambdaThreadDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter a message: ");
        String message = sc.nextLine();

        Runnable task = () ->
                System.out.println(Thread.currentThread().getName() + " says: " + message);

        Thread thread = new Thread(task, "worker");
        thread.start();
    }
}
