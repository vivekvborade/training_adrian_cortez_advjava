import java.util.*;

public class ShapeDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("Enter circle or square (or exit to quit): ");
            String choice = sc.nextLine().trim().toLowerCase();

            if (choice.equals("exit")) break;

            // Shape s = new Shape();   // compile error: Shape is abstract
            Shape s;
            switch (choice) {
                case "circle" -> s = new Circle(readPositive(sc, "Enter the radius: "));
                case "square" -> s = new Square(readPositive(sc, "Enter the side: "));
                default -> {
                    System.out.println("I don't know that shape.");
                    continue;           // ask again
                }
            }
            s.describe();
        }

        System.out.println("Goodbye!");
        sc.close();
    }

    // asks again until the user types a number greater than 0
    static double readPositive(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double value = Double.parseDouble(sc.nextLine().trim());
                if (value > 0) return value;
                System.out.println("It must be greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }
}

abstract class Shape {
    abstract double area();          // no body: every subclass must supply one

    void describe() {                // abstract classes can still have normal methods
        System.out.printf("%s area = %.2f%n", getClass().getSimpleName(), area());
    }
}

class Circle extends Shape {
    private double radius;

    Circle(double radius) {
        this.radius = radius;
    }

    @Override
    double area() {
        return Math.PI * radius * radius;
    }
}

class Square extends Shape {
    private double side;

    Square(double side) {
        this.side = side;
    }

    @Override
    double area() {
        return side * side;
    }
}