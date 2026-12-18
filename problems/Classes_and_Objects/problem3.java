import java.util.Scanner;

public class CounterDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("Cars created: " + Car.getCount());

        while (true) {
            System.out.print("Enter a car model (or type done to finish): ");
            String model = sc.nextLine().trim();

            if (model.equalsIgnoreCase("done")) break;
            if (model.isEmpty()) continue;          // skip blank lines

            new Car(model);                         // the constructor adds 1 to count
            System.out.println("Created " + model + " -> cars so far: " + Car.getCount());
        }

        System.out.println("Cars created: " + Car.getCount());
        sc.close();
    }
}

class Car {
    private static int count = 0;   // one copy shared by every Car
    private String model;

    Car(String model) {
        this.model = model;
        count++;                    // every constructor call adds one
    }

    static int getCount() {
        return count;
    }
}