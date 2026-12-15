import java.util.*;

public class EmployeeDemo {
    public static void main(String[] args) {
        Employee e1 = new Employee(101, "Adrian");
        Employee e2 = new Employee(101, "A. Cortez");   // same id, different name
        Employee e3 = new Employee(102, "Maria");

        System.out.println("e1 == e2      : " + (e1 == e2));        // different objects
        System.out.println("e1.equals(e2) : " + e1.equals(e2));
        System.out.println("e1.equals(e3) : " + e1.equals(e3));
        System.out.println("same hashCode : " + (e1.hashCode() == e2.hashCode()));

        Set<Employee> set = new HashSet<>();
        set.add(e1);
        set.add(e2);                 // treated as a duplicate
        set.add(e3);
        System.out.println("HashSet size  : " + set.size());
    }
}


class Employee {
    private int id;
    private String name;

    Employee(int id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;                          // same object
        if (!(o instanceof Employee other)) return false;    // null or different type
        return id == other.id;                               // equal when ids match
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);     // use the same field(s) as equals
    }

    @Override
    public String toString() {
        return "Employee{id=" + id + ", name='" + name + "'}";
    }
}

