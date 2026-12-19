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