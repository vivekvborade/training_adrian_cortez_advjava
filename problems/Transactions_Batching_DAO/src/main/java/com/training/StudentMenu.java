package com.training;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

// The menu used by problem4 and problem5. It only talks to the StudentDao interface.
final class StudentMenu {
    private StudentMenu() {
    }

    static void run(StudentDao dao) {
        Scanner sc = new Scanner(System.in);
        try {
            while (true) {
                System.out.println();
                String choice = Input.readText(sc, "1) Add  2) Find by id  3) List all  4) Delete  5) Exit: ", 10);
                try {
                    switch (choice) {
                        case "1" -> {
                            Student saved = dao.save(new Student(0, Input.readText(sc, "Name : ", 100), Input.readEmail(sc, "Email: ")));
                            System.out.println("Saved: " + saved);
                        }
                        case "2" -> {
                            int id = Input.readInt(sc, "Student id: ");
                            System.out.println(dao.findById(id).map(Student::toString).orElse("There is no student with id " + id + "."));
                        }
                        case "3" -> {
                            List<Student> students = dao.findAll();
                            students.forEach(student -> System.out.println("  " + student));
                            System.out.println(students.size() + " student(s)");
                        }
                        case "4" -> {
                            int id = Input.readInt(sc, "Student id: ");
                            System.out.println(dao.delete(id) ? "Deleted student " + id + "." : "There is no student with id " + id + ".");
                        }
                        case "5" -> {
                            System.out.println("Goodbye!");
                            return;
                        }
                        default -> System.out.println("Please choose 1 to 5.");
                    }
                } catch (SQLException e) {
                    System.out.println(Db.DUPLICATE.equals(e.getSQLState())
                            ? "Error: that email is already used." : "Error: " + Db.explain(e));
                }
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nInput closed. Goodbye!");
        }
    }
}
