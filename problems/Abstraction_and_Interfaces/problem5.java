public class SealedDemo {
    public static void main(String[] args) {
        Vehicle[] vehicles = { new Car(), new Bike() };
        for (Vehicle v : vehicles) {
            System.out.println(v.describe());
        }
    }
}

sealed interface Vehicle permits Car, Bike {
    String describe();
}

// permitted classes must be final, sealed or non-sealed
final class Car implements Vehicle {
    public String describe() {
        return "Car with 4 wheels";
    }
}

final class Bike implements Vehicle {
    public String describe() {
        return "Bike with 2 wheels";
    }
}

