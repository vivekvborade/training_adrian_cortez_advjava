public class FinalDemo {
    public static void main(String[] args) {
        new Child().show();
    }
}

class Parent {
    final void show() {
        System.out.println("Parent's final show()");
    }
}

class Child extends Parent {
    @Override
    void show() {                    // not allowed: show() is final in Parent
        System.out.println("Child's show()");
    }
}