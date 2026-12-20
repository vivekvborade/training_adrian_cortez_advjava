import java.util.Scanner;

public class ProductDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Product name: ");
        String name = sc.nextLine().trim();

        // keeps asking until the record accepts the price
        while (true) {
            System.out.print("Price: ");
            try {
                double price = Double.parseDouble(sc.nextLine().trim());
                Product p = new Product(name, price);

                System.out.println("Created: " + p);     // toString() is generated
                System.out.println("Name   : " + p.name());
                System.out.println("Price  : " + p.price());
                break;
            } catch (NumberFormatException e) {          // not a number
                System.out.println("Please enter a number.");
            } catch (IllegalArgumentException e) {       // rejected by the record
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}

record Product(String name, double price) {
    Product {                        // compact constructor: runs before the fields are set
        if (!(price > 0)) {
            throw new IllegalArgumentException("price must be greater than 0");
        }
    }
}
