import java.util.Scanner;

public class AnonymousDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter a message: ");
        String message = sc.nextLine();

        Runnable task = new Runnable() {                 // a class with no name, made on the spot
            @Override
            public void run() {
                System.out.println("Message: " + message);
            }
        };                                               // this semicolon is needed

        task.run();
    }
}
