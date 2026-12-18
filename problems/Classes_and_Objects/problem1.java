public class RectangleDemo {
    public static void main(String[] args) {
        Rectangle r = new Rectangle(5, 3);
        System.out.println("Area      = " + r.area());
        System.out.println("Perimeter = " + r.perimeter());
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

