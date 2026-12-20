import java.util.Scanner;

public class CarDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Car model: ");
        String model = sc.nextLine().trim();
        int horsepower = readInt(sc, "Engine horsepower: ");

        Car car = new Car(model);
        Car.Engine engine = car.new Engine(horsepower);  // an inner object needs an outer object
        engine.start();
    }

    // keeps asking until the user types a whole number above 0
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int n = Integer.parseInt(sc.nextLine().trim());
                if (n > 0) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // not a number: fall through to the message below
            }
            System.out.println("Please enter a whole number above 0.");
        }
    }
}

class Car {
    private String model;

    Car(String model) {
        this.model = model;
    }

    class Engine {                   // inner class: belongs to one Car object
        private int horsepower;

        Engine(int horsepower) {
            this.horsepower = horsepower;
        }

        void start() {               // can use the Car's private field directly
            System.out.println(model + ": " + horsepower + " hp engine started");
        }
    }
}
