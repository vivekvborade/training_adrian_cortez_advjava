import java.util.*;

public class AnimalDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("Enter dog, cat or animal (or exit to quit): ");
            String choice = sc.nextLine().trim().toLowerCase();

            if (choice.equals("exit")) break;

            Animal a;                        // parent type can hold any subclass
            switch (choice) {
                case "dog" -> a = new Dog();
                case "cat" -> a = new Cat();
                case "animal" -> a = new Animal();
                default -> {
                    System.out.println("I don't know that animal.");
                    continue;                // ask again
                }
            }
            a.sound();                       // runs the version for the object created
        }

        System.out.println("Goodbye!");
        sc.close();
    }
}

class Animal {
    void sound() {
        System.out.println("Some generic animal sound");
    }
}

class Dog extends Animal {
    @Override                       // compiler checks this really overrides a parent method
    void sound() {
        System.out.println("Dog says: Woof");
    }
}

class Cat extends Animal {
    @Override
    void sound() {
        System.out.println("Cat says: Meow");
    }
}