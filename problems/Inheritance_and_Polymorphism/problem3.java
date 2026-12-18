import java.util.Scanner;

public class OverloadDemo {
    // same name, different parameter lists = overloading (decided at compile time)
    static int add(int a, int b) {
        return a + b;
    }

    static int add(int a, int b, int c) {
        return a + b + c;
    }

    static double add(double a, double b) {
        return a + b;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("1) Add two ints   2) Add three ints   3) Add two doubles   4) Exit");
            System.out.print("Choose an option: ");
            String choice = sc.nextLine().trim();

            if (choice.equals("4")) break;

            switch (choice) {
                case "1" -> {
                    int a = readInt(sc, "First number: ");
                    int b = readInt(sc, "Second number: ");
                    System.out.println("Sum = " + add(a, b));       // add(int, int)
                }
                case "2" -> {
                    int a = readInt(sc, "First number: ");
                    int b = readInt(sc, "Second number: ");
                    int c = readInt(sc, "Third number: ");
                    System.out.println("Sum = " + add(a, b, c));    // add(int, int, int)
                }
                case "3" -> {
                    double a = readDouble(sc, "First number: ");
                    double b = readDouble(sc, "Second number: ");
                    System.out.println("Sum = " + add(a, b));       // add(double, double)
                }
                default -> System.out.println("Please choose 1, 2, 3 or 4.");
            }
            System.out.println();
        }

        System.out.println("Goodbye!");
        sc.close();
    }

    // asks again until the user types a whole number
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

    // asks again until the user types a number (decimals allowed)
    static double readDouble(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Double.parseDouble(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }
}