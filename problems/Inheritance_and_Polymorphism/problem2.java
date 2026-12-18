import java.util.Scanner;

public class VehicleDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        String brand = readText(sc, "Enter the car brand: ");
        String model = readText(sc, "Enter the car model: ");

        Car car = new Car(brand, model);
        car.showDetails();
        sc.close();
    }

    // asks again until the user types something
    static String readText(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String text = sc.nextLine().trim();
            if (!text.isEmpty()) return text;
            System.out.println("This can't be blank.");
        }
    }
}

class Vehicle {
    protected String brand;
    protected int wheels;

    Vehicle(String brand, int wheels) {
        System.out.println("Vehicle constructor runs first");
        this.brand = brand;
        this.wheels = wheels;
    }
}

class Car extends Vehicle {
    private String model;

    Car(String brand, String model) {
        super(brand, 4);            // must be the first statement in the constructor
        System.out.println("Car constructor runs second");
        this.model = model;
    }

    void showDetails() {
        System.out.println(brand + " " + model + " has " + wheels + " wheels");
    }
}