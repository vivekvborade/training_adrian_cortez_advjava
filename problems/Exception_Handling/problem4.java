import java.util.Scanner;

public class AgeDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter your age: ");
        try {
            int age = Integer.parseInt(sc.nextLine().trim());
            checkAge(age);
            System.out.println("Age accepted: " + age);
        } catch (InvalidAgeException e) {
            System.out.println("InvalidAgeException: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a whole number.");
        }
    }

    // throws = "this method might throw it"; throw = actually throws it
    static void checkAge(int age) throws InvalidAgeException {
        if (age < 18) {
            throw new InvalidAgeException("age must be 18 or over, but was " + age);
        }
    }
}

class InvalidAgeException extends Exception {            // extends Exception: a checked exception
    InvalidAgeException(String message) {
        super(message);              // getMessage() returns this
    }
}
