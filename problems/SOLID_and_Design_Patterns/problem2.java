import java.util.Scanner;

public class FactoryDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Shape (circle or square): ");
        String type = sc.nextLine();
        double size = readPositive(sc, "Radius or side: ");

        try {
            Shape shape = ShapeFactory.create(type, size);       // main never says "new Circle"
            System.out.printf("%s with area %.2f%n", shape.getClass().getSimpleName(), shape.area());
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // keeps asking until the user types a number above 0
    static double readPositive(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double n = Double.parseDouble(sc.nextLine().trim());
                if (n > 0) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // not a number: fall through to the message below
            }
            System.out.println("Please enter a number above 0.");
        }
    }
}

class ShapeFactory {
    static Shape create(String type, double size) {
        return switch (type.trim().toLowerCase()) {
            case "circle" -> new Circle(size);
            case "square" -> new Square(size);
            default -> throw new IllegalArgumentException("unknown shape: " + type);
        };
    }
}

interface Shape {
    double area();
}

class Circle implements Shape {
    private final double radius;

    Circle(double radius) {
        this.radius = radius;
    }

    @Override
    public double area() {
        return Math.PI * radius * radius;
    }
}

class Square implements Shape {
    private final double side;

    Square(double side) {
        this.side = side;
    }

    @Override
    public double area() {
        return side * side;
    }
}
