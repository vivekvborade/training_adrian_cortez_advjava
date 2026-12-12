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

public class CounterDemo {
    public static void main(String[] args) {
        System.out.println("Cars created: " + Car.getCount());
        new Car("Civic");
        new Car("Corolla");
        new Car("Mustang");
        System.out.println("Cars created: " + Car.getCount());
    }
}