import java.util.Scanner;

public class AdderDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        Adder adder = (a, b) -> a + b;                   // the body of add()

        int x = readInt(sc, "First number: ");
        int y = readInt(sc, "Second number: ");
        System.out.println(x + " + " + y + " = " + adder.add(x, y));
    }

    // keeps asking until the user types a whole number
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}

@FunctionalInterface                 // compile error if it has more than one abstract method
interface Adder {
    int add(int a, int b);
}
