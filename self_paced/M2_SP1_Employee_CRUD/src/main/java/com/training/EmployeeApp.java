package com.training;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

// SP1: a menu-driven console app for the employee table
public class EmployeeApp {
    private final EmployeeDao dao;
    private final Input in;

    EmployeeApp(EmployeeDao dao, Input in) {
        this.dao = dao;
        this.in = in;
    }

    public static void main(String[] args) {
        Input in = new Input(new Scanner(System.in));
        try {
            EmployeeDao dao = new JdbcEmployeeDao(Db.fromProperties());
            new EmployeeApp(dao, in).run();
        } catch (SQLException e) {
            System.out.println("Could not start: " + Db.explain(e));
        }
    }

    void run() {
        System.out.println("EMPLOYEE MANAGEMENT");
        try {
            while (true) {
                System.out.println();
                System.out.println("1) Add  2) Update  3) Delete  4) Find by id  5) List by department  6) Exit");
                String choice = in.line("Choose an option: ");
                try {
                    switch (choice) {
                        case "1" -> add();
                        case "2" -> update();
                        case "3" -> delete();
                        case "4" -> findById();
                        case "5" -> listByDepartment();
                        case "6" -> {
                            System.out.println("Goodbye!");
                            return;
                        }
                        default -> System.out.println("Please choose 1 to 6.");
                    }
                } catch (SQLException e) {
                    // one failed action doesn't end the program
                    System.out.println("Error: " + Db.explain(e) + " Nothing was changed.");
                }
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println();
            System.out.println("Input closed. Goodbye!");
        }
    }

    private void add() throws SQLException {
        Employee employee = new Employee(0,
                in.text("Name", null, 100),
                in.email(null),
                department(in.text("Department", null, 50)),
                in.salary(null),
                in.joiningDate(null));
        System.out.println("Added with id " + dao.add(employee).id() + ".");
    }

    private void update() throws SQLException {
        Optional<Employee> found = dao.findById(in.id("Employee id: "));
        if (found.isEmpty()) {
            System.out.println("There is no employee with that id.");
            return;
        }
        Employee old = found.get();
        System.out.println("Press Enter to keep a value.");
        Employee changed = new Employee(old.id(),
                in.text("Name", old.name(), 100),
                in.email(old.email()),
                department(in.text("Department", old.department(), 50)),
                in.salary(old.salary()),
                in.joiningDate(old.joiningDate()));

        if (changed.equals(old)) {
            System.out.println("Nothing changed.");
        } else if (dao.update(changed)) {
            System.out.println("Updated.");
        } else {
            System.out.println("That employee was deleted in the meantime.");
        }
    }


    // "engineering" becomes "Engineering" if that department already exists, so there are no near-duplicates
    private String department(String typed) throws SQLException {
        for (String existing : dao.departments()) {
            if (existing.equalsIgnoreCase(typed)) {
                return existing;
            }
        }
        return typed;
    }
    private void delete() throws SQLException {
        int id = in.id("Employee id: ");
        Optional<Employee> found = dao.findById(id);
        if (found.isEmpty()) {
            System.out.println("There is no employee with that id.");
            return;
        }
        System.out.println(Employee.header());
        System.out.println(found.get());
        if (!in.yes("Delete this employee? (y/n): ")) {
            System.out.println("Not deleted.");
        } else {
            System.out.println(dao.delete(id) ? "Deleted." : "That employee was already deleted.");
        }
    }

    private void findById() throws SQLException {
        Optional<Employee> found = dao.findById(in.id("Employee id: "));
        if (found.isEmpty()) {
            System.out.println("There is no employee with that id.");
        } else {
            System.out.println(Employee.header());
            System.out.println(found.get());
        }
    }

    private void listByDepartment() throws SQLException {
        List<String> departments = dao.departments();
        if (departments.isEmpty()) {
            System.out.println("There are no employees yet.");
            return;
        }
        System.out.println("Departments: " + String.join(", ", departments));
        String department = in.text("Department", null, 50);

        List<Employee> employees = dao.findByDepartment(department);
        if (employees.isEmpty()) {
            System.out.println("Nobody works in " + department + ".");
            return;
        }
        System.out.println(Employee.header());
        employees.forEach(System.out::println);

        BigDecimal total = employees.stream().map(Employee::salary).reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.printf("%d employee(s), total salary Rs %,.2f%n", employees.size(), total);
    }
}
