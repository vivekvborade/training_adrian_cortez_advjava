import java.util.Scanner;

public class PointDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        int x = readInt(sc, "Enter x: ");
        int y = readInt(sc, "Enter y: ");
        Point p1 = new Point(x, y);

        int dx = readInt(sc, "Move x by: ");
        int dy = readInt(sc, "Move y by: ");
        Point p2 = p1.move(dx, dy);  // gives back a new Point

        System.out.println("Original point: " + p1);     // unchanged
        System.out.println("Moved point   : " + p2);

        // p1.x = 10;                // won't compile: x is private and final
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

final class Point {                  // final: no subclass can change how it behaves
    private final int x;             // final: set once, in the constructor
    private final int y;

    Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    int getX() {                     // getters only, no setters
        return x;
    }

    int getY() {
        return y;
    }

    Point move(int dx, int dy) {     // returns a new Point instead of changing this one
        return new Point(x + dx, y + dy);
    }

    @Override
    public String toString() {
        return "Point(" + x + ", " + y + ")";
    }
}
