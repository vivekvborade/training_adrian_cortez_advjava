import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class AgeCalculator {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        LocalDate birthDate = readBirthDate(sc);
        LocalDate today = LocalDate.now();

        Period age = Period.between(birthDate, today);
        System.out.println("Today: " + today);
        System.out.println("Age  : " + age.getYears() + " years");
    }

    // keeps asking until the user types a real date that isn't in the future
    static LocalDate readBirthDate(Scanner sc) {
        while (true) {
            System.out.print("Date of birth (YYYY-MM-DD): ");
            try {
                LocalDate date = LocalDate.parse(sc.nextLine().trim());
                if (!date.isAfter(LocalDate.now())) {
                    return date;
                }
                System.out.println("That date is in the future.");
            } catch (DateTimeParseException e) {
                System.out.println("Please enter a real date, like 2000-05-31.");
            }
        }
    }
}
