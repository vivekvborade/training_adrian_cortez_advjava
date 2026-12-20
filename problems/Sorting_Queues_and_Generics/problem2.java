import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

public class ComparatorDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<Student> students = readStudents(sc);

        students.sort(new NameComparator());             // the sort rule is passed in
        System.out.println("By name, A to Z:");
        for (Student s : students) {
            System.out.println("  " + s);
        }
    }

    // reads name and marks until the user types done
    static List<Student> readStudents(Scanner sc) {
        List<Student> students = new ArrayList<>();
        while (true) {
            System.out.print("Student name (or done): ");
            String name = sc.nextLine().trim();
            if (name.equalsIgnoreCase("done")) {
                return students;
            }
            students.add(new Student(name, readInt(sc, "Marks for " + name + ": ")));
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

class NameComparator implements Comparator<Student> {    // separate from the Student class
    @Override
    public int compare(Student a, Student b) {
        return a.getName().compareToIgnoreCase(b.getName());
    }
}

class Student {
    private String name;
    private int marks;

    Student(String name, int marks) {
        this.name = name;
        this.marks = marks;
    }

    String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name + " (" + marks + ")";
    }
}
