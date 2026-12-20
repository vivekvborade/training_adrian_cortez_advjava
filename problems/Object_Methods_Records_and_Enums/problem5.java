import java.util.Scanner;

public class SizeDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("Sizes:");
        for (Size s : Size.values()) {                   // every constant, in order
            System.out.printf("  %-6s $%.2f%n", s, s.getPrice());
        }

        // keeps asking until the user types a real size
        while (true) {
            System.out.print("Choose a size: ");
            try {
                Size size = Size.valueOf(sc.nextLine().trim().toUpperCase());
                System.out.printf("You chose %s: $%.2f%n", size, size.getPrice());
                break;
            } catch (IllegalArgumentException e) {       // no constant with that name
                System.out.println("Please type small, medium or large.");
            }
        }
    }
}

enum Size {
    SMALL(2.50), MEDIUM(3.50), LARGE(4.50);              // each one calls the constructor

    private final double price;

    Size(double price) {             // enum constructors are always private
        this.price = price;
    }

    double getPrice() {
        return price;
    }
}
