import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Scanner;

public class PriorityQueueDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Queue<Integer> queue = new PriorityQueue<>();

        while (true) {
            System.out.print("Enter a whole number (or done): ");
            String text = sc.nextLine().trim();
            if (text.equalsIgnoreCase("done")) {
                break;
            }
            try {
                queue.add(Integer.parseInt(text));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }

        System.out.print("Smallest to largest:");
        while (!queue.isEmpty()) {
            System.out.print(" " + queue.poll());        // poll() removes the smallest
        }
        System.out.println();
    }
}
