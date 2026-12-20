import java.util.Scanner;

public class ConvertDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("Enter a whole number (like 123): ");
            String text = sc.nextLine().trim();
            try {
                int number = Integer.parseInt(text);     // String -> int
                String back = String.valueOf(number);    // int -> String

                System.out.println("As an int   : " + number + ", plus 1 = " + (number + 1));
                System.out.println("As a String : " + back + ", plus 1 = " + (back + 1));
                break;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}
