import java.util.*;

class AgeCheck {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter age: ");
        int age = sc.nextInt();

        String status = (age >= 18) ? "Adult" : "Minor";
        System.out.println(status);
        sc.close();
    }
}