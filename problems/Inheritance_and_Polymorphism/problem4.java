import java.util.Scanner;

public class PolymorphismDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        int count = readCount(sc, "How many animals? ");

        // the array type is Animal, but each element can be a different subclass
        Animal[] animals = new Animal[count];
        for (int i = 0; i < animals.length; i++) {
            animals[i] = readAnimal(sc, "Animal " + (i + 1) + " (dog, cat, cow or animal): ");
        }

        System.out.println();
        for (Animal a : animals) {
            // runtime polymorphism: the JVM calls the object's own sound()
            System.out.print(a.getClass().getSimpleName() + ": ");
            a.sound();
        }
        sc.close();
    }

    // asks again until the user types a whole number of 1 or more
    static int readCount(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int value = Integer.parseInt(sc.nextLine().trim());
                if (value > 0) return value;
                System.out.println("Please enter 1 or more.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    // turns the typed word into the matching object, asking again if it's unknown
    static Animal readAnimal(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            switch (sc.nextLine().trim().toLowerCase()) {
                case "dog" -> { return new Dog(); }
                case "cat" -> { return new Cat(); }
                case "cow" -> { return new Cow(); }
                case "animal" -> { return new Animal(); }
                default -> System.out.println("I don't know that animal.");
            }
        }
    }
}

class Animal {
    void sound() {
        System.out.println("Some generic animal sound");
    }
}

class Dog extends Animal {
    @Override
    void sound() {
        System.out.println("Woof");
    }
}

class Cat extends Animal {
    @Override
    void sound() {
        System.out.println("Meow");
    }
}

class Cow extends Animal {
    @Override
    void sound() {
        System.out.println("Moo");
    }
}