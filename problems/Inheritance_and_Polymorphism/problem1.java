
public class AnimalDemo {
    public static void main(String[] args) {
        new Animal().sound();
        new Dog().sound();
        new Cat().sound();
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
