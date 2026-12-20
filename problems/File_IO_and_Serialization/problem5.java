import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class SerializeDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("Student name: ");
        String name = sc.nextLine().trim();
        int marks = readInt(sc, "Marks: ");

        Student student = new Student(name, marks);
        Path path = Path.of("student.ser");

        try {
            // serialize: object -> bytes in a file
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(path))) {
                out.writeObject(student);
            }
            System.out.println("Saved to " + path);

            // deserialize: bytes in a file -> a new object
            try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(path))) {
                Student copy = (Student) in.readObject();        // readObject returns Object
                System.out.println("Loaded: " + copy);
                System.out.println("Same object? " + (copy == student));
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Error: " + e);
        }
    }

    // keeps asking until the user types a whole number
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}

class Student implements Serializable {                  // needed, or writeObject throws
    private static final long serialVersionUID = 1L;     // version number of this class

    private String name;
    private int marks;

    Student(String name, int marks) {
        this.name = name;
        this.marks = marks;
    }

    @Override
    public String toString() {
        return "Student{name='" + name + "', marks=" + marks + "}";
    }
}
