import java.util.*;

class Temperature {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter temperature in Celsius: ");
        double c = sc.nextDouble();

        // use 9.0 / 5, not 9 / 5: integer division would give 1
        double f = c * 9.0 / 5 + 32;

        System.out.printf("%.1f C = %.1f F%n", c, f);
        sc.close();
    }
}