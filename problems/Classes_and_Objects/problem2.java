import java.util.*;

public class StudentDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        int count = readInt(sc, "How many students? ");
        Student[] students = new Student[count];

        for (int i = 0; i < count; i++) {
            System.out.println("Student " + (i + 1) + ":");
            int id = readInt(sc, "  ID: ");

            System.out.print("  Name: ");
            String name = sc.nextLine().trim();

            System.out.print("  Course (press Enter to skip): ");
            String course = sc.nextLine().trim();

            if (course.isEmpty()) {
                students[i] = new Student(id, name);           // constructor 1
            } else {
                students[i] = new Student(id, name, course);   // constructor 2
            }
        }

        System.out.println();
        for (Student s : students) {
            s.printDetails();
        }
        sc.close();
    }

    // reads a whole line and turns it into an int, asking again if it isn't one
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}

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