class Student {
    private int id;
    private String name;
    private String course;

    // constructor 1: only id and name, course gets a default
    Student(int id, String name) {
        this(id, name, "Not enrolled");   // constructor chaining with this(...)
    }

    // constructor 2: all fields
    Student(int id, String name, String course) {
        this.id = id;
        this.name = name;
        this.course = course;
    }

    void printDetails() {
        System.out.println("ID: " + id + ", Name: " + name + ", Course: " + course);
    }
}

public class StudentDemo {
    public static void main(String[] args) {
        Student s1 = new Student(1, "Adrian");
        Student s2 = new Student(2, "Maria", "Java Full-Stack");
        s1.printDetails();
        s2.printDetails();
    }
}