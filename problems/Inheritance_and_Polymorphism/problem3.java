
    public static void main(String[] args) {
        System.out.println("add(2, 3)       = " + add(2, 3));
        System.out.println("add(2, 3, 4)    = " + add(2, 3, 4));
        System.out.println("add(2.5, 3.25)  = " + add(2.5, 3.25));
    }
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

}