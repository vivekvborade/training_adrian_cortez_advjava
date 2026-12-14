public class ShapeDemo {
    public static void main(String[] args) {
        // Shape s = new Shape();   // compile error: Shape is abstract
        Shape[] shapes = { new Circle(2), new Square(3) };
        for (Shape s : shapes) {
            s.describe();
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
