public class PolymorphismDemo {
    public static void main(String[] args) {
        // the array type is Animal, but each element is a different subclass
        Animal[] animals = { new Dog(), new Cat(), new Cow(), new Animal() };

        for (Animal a : animals) {
            // runtime polymorphism: the JVM calls the object's own sound()
            System.out.print(a.getClass().getSimpleName() + ": ");
            a.sound();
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