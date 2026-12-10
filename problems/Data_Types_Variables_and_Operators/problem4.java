import java.util.*;

class Swap {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter a: ");
        int a = sc.nextInt();
        System.out.print("Enter b: ");
        int b = sc.nextInt();

        System.out.println("Before: a = " + a + ", b = " + b);
        a = a + b;   // a holds the total
        b = a - b;   // total - old b = old a
        a = a - b;   // total - old a = old b
        System.out.println("After:  a = " + a + ", b = " + b);
        sc.close();
    }
}