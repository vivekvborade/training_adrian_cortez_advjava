abstract class Shape {
    abstract double calculateArea();
}

class Circle extends Shape {
    private final double radius;

    Circle(double radius) {
        this.radius = radius;
    }

    @Override
    double calculateArea() {
        return Math.PI * radius * radius;
    }
}

class Rectangle extends Shape {
    private final double width;
    private final double height;

    Rectangle(double width, double height) {
        this.width = width;
        this.height = height;
    }

    @Override
    double calculateArea() {
        return width * height;
    }
}

class Triangle extends Shape {
    private final double base;
    private final double height;

    Triangle(double base, double height) {
        this.base = base;
        this.height = height;
    }

    @Override
    double calculateArea() {
        return 0.5 * base * height;
    }
}

public class ShapeAreaCalculator {
    public static void main(String[] args) {
        Shape shape = new Circle(10);
        System.out.println("Circle area: " + shape.calculateArea());

        shape = new Rectangle(10, 5);
        System.out.println("Rectangle area: " + shape.calculateArea());

        shape = new Triangle(5, 5);
        System.out.println("Triangle area: " + shape.calculateArea());
    }
}
