// Constructors execute in order: Person → Employee → Manager. Each super() call initializes the parent before the child constructor continues.
class Person {
    private final String name;
    private final int age;

    Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    void displayDetails() {
        System.out.println("Name: " + name);
        System.out.println("Age: " + age);
    }
}

class EmployeeTest extends Person {
    private final String employeeId;
    private final double salary;

    EmployeeTest(String name, int age, String employeeId, double salary) {
        super(name, age);
        this.employeeId = employeeId;
        this.salary = salary;
    }

    @Override
    void displayDetails() {
        super.displayDetails();
        System.out.println("Employee ID: " + employeeId);
        System.out.println("Salary: " + salary);
    }
}

class Manager extends EmployeeTest {
    private final String department;
    private final int teamSize;

    Manager(String name, int age, String employeeId, double salary, String department, int teamSize) {
        super(name, age, employeeId, salary);
        this.department = department;
        this.teamSize = teamSize;
    }

    @Override
    void displayDetails() {
        super.displayDetails();
        System.out.println("Department: " + department);
        System.out.println("Team size: " + teamSize);
    }
}

public class EmployeeManagement {
    public static void main(String[] args) {
        Manager manager = new Manager("Bobby", 40, "E101", 85000.0, "Info Tech", 8);

        manager.displayDetails();
    }
}
