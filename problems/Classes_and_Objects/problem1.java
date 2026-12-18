import java.util.Scanner;

public class RectangleDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        double length = readPositive(sc, "Enter the length: ");
        double width = readPositive(sc, "Enter the width: ");

        Rectangle r = new Rectangle(length, width);
        System.out.println("Area      = " + r.area());
        System.out.println("Perimeter = " + r.perimeter());
        sc.close();
    }

    // keeps asking until the user types a number greater than 0
    static double readPositive(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (sc.hasNextDouble()) {
                double value = sc.nextDouble();
                if (value > 0) return value;
                System.out.println("It must be greater than 0.");
            } else {
                System.out.println("Please enter a number.");
                sc.next();               // throw away the bad input
            }
        }
    }
}

class Rectangle {
    private double length;
    private double width;

    Rectangle(double length, double width) {
        this.length = length;   // 'this' separates the field from the parameter
        this.width = width;
    }

    double area() {
        return length * width;
    }

    double perimeter() {
        return 2 * (length + width);
    }
}