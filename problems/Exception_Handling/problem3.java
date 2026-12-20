import java.util.Scanner;

public class ParseDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter some text (try abc, then 123): ");
        String text = sc.nextLine();

        try {
            int number = Integer.parseInt(text);         // throws if text isn't a whole number
            System.out.println("Parsed: " + number);
        } catch (NumberFormatException e) {
            System.out.println("Not a whole number. " + e.getMessage());
        }
    }
}
