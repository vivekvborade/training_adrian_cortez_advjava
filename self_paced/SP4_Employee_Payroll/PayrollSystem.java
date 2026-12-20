import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

public class PayrollSystem {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    private final Scanner sc = new Scanner(System.in);
    private final List<Employee> employees = new ArrayList<>();      // all three types in one list

    public static void main(String[] args) {
        new PayrollSystem().run();
    }

    void run() {
        System.out.println("EMPLOYEE PAYROLL (monthly)");
        try {
            while (true) {
                System.out.println();
                String type = readLine("Add a manager, developer or intern (or done): ").toLowerCase();
                switch (type) {
                    case "manager", "developer", "intern" -> addEmployee(type);
                    case "done" -> {
                        printPayslips();
                        return;
                    }
                    default -> System.out.println("Please type manager, developer, intern or done.");
                }
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println();
            System.out.println("Input closed. Goodbye!");
        }
    }

    private void addEmployee(String type) {
        int id = readId();
        String name = readName();

        Employee employee = switch (type) {
            case "manager" -> new Manager(id, name, readAmount("Base salary: "), readAmount("Bonus: "));
            case "developer" -> new Developer(id, name, readAmount("Base salary: "),
                    readAmount("Overtime hours: "), readAmount("Pay per overtime hour: "));
            default -> new Intern(id, name, readAmount("Stipend: "));
        };

        if (employees.contains(employee)) {              // contains() uses our equals()
            System.out.println("Not added: there is already an employee with id " + id + ".");
        } else {
            employees.add(employee);
            System.out.println("Added " + employee);
        }
    }

    private void printPayslips() {
        BigDecimal totalNet = BigDecimal.ZERO;
        for (Employee employee : employees) {            // no need to check which type each one is
            System.out.println();
            employee.printPayslip();
            totalNet = totalNet.add(employee.netSalary());
        }
        System.out.println();
        System.out.println("Employees paid: " + employees.size() + ", total net pay: " + Money.format(totalNet));
    }

    // ---------- input: each method keeps asking until the answer is valid ----------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private int readId() {
        while (true) {
            try {
                int id = Integer.parseInt(readLine("Id: "));
                if (id > 0) {
                    return id;
                }
            } catch (NumberFormatException e) {
                // not a number: fall through to the message below
            }
            System.out.println("Please enter a whole number above 0.");
        }
    }

    private String readName() {
        while (true) {
            String name = readLine("Name: ");
            if (!name.isEmpty()) {
                return name;
            }
            System.out.println("The name can't be empty.");
        }
    }

    private BigDecimal readAmount(String prompt) {
        while (true) {
            try {
                BigDecimal amount = new BigDecimal(readLine(prompt));
                if (amount.signum() < 0) {
                    System.out.println("This can't be negative.");
                } else if (amount.scale() > 2) {
                    System.out.println("Please use at most 2 decimal places.");
                } else if (amount.compareTo(MAX_AMOUNT) > 0) {
                    System.out.println("That number is too big.");
                } else {
                    return amount;
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }
}

// Anything that pays tax. The slabs are in one place, so every class shares the same rules.
interface Taxable {
    // Example slabs for one month: change these numbers to use different ones.
    // LIMITS[i] is where slab i ends. The last rate covers everything above the last limit.
    BigDecimal[] LIMITS = { new BigDecimal("25000"), new BigDecimal("50000"), new BigDecimal("100000") };
    BigDecimal[] RATES = { new BigDecimal("0.00"), new BigDecimal("0.10"), new BigDecimal("0.20"),
            new BigDecimal("0.30") };

    BigDecimal taxableIncome();

    // each rate applies only to the part of the income inside its own slab
    default BigDecimal calculateTax() {
        BigDecimal income = taxableIncome();
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal start = BigDecimal.ZERO;

        for (int i = 0; i < RATES.length && income.compareTo(start) > 0; i++) {
            BigDecimal end = i < LIMITS.length ? income.min(LIMITS[i]) : income;
            tax = tax.add(end.subtract(start).multiply(RATES[i]));
            start = end;
        }
        return tax.setScale(2, RoundingMode.HALF_UP);
    }
}

abstract class Employee implements Taxable {
    private final int id;
    private final String name;

    Employee(int id, String name) {
        this.id = id;
        this.name = name;
    }

    abstract BigDecimal calculateSalary();               // every subclass has its own formula

    abstract String salaryDetails();                     // how that salary was worked out

    @Override
    public BigDecimal taxableIncome() {
        return calculateSalary();
    }

    BigDecimal netSalary() {
        return calculateSalary().subtract(calculateTax());
    }

    void printPayslip() {
        System.out.println("PAYSLIP: " + this);
        System.out.println("  " + salaryDetails());
        System.out.printf("  %-12s %20s%n", "Gross salary", Money.format(calculateSalary()));
        System.out.printf("  %-12s %20s%n", "Tax", Money.format(calculateTax()));
        System.out.printf("  %-12s %20s%n", "Net salary", Money.format(netSalary()));
    }

    // two employees are the same person if their ids match
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Employee other)) return false;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);     // must use the same field as equals
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " #" + id + " " + name;
    }
}

class Manager extends Employee {
    private final BigDecimal baseSalary;
    private final BigDecimal bonus;

    Manager(int id, String name, BigDecimal baseSalary, BigDecimal bonus) {
        super(id, name);
        this.baseSalary = baseSalary;
        this.bonus = bonus;
    }

    @Override
    BigDecimal calculateSalary() {
        return baseSalary.add(bonus);
    }

    @Override
    String salaryDetails() {
        return "Base " + Money.format(baseSalary) + " + bonus " + Money.format(bonus);
    }
}

class Developer extends Employee {
    private final BigDecimal baseSalary;
    private final BigDecimal overtimeHours;
    private final BigDecimal hourlyRate;

    Developer(int id, String name, BigDecimal baseSalary, BigDecimal overtimeHours, BigDecimal hourlyRate) {
        super(id, name);
        this.baseSalary = baseSalary;
        this.overtimeHours = overtimeHours;
        this.hourlyRate = hourlyRate;
    }

    @Override
    BigDecimal calculateSalary() {
        BigDecimal overtimePay = overtimeHours.multiply(hourlyRate).setScale(2, RoundingMode.HALF_UP);
        return baseSalary.add(overtimePay);
    }

    @Override
    String salaryDetails() {
        return "Base " + Money.format(baseSalary) + " + overtime " + overtimeHours.toPlainString()
                + " h x " + Money.format(hourlyRate);
    }
}

class Intern extends Employee {
    private final BigDecimal stipend;

    Intern(int id, String name, BigDecimal stipend) {
        super(id, name);
        this.stipend = stipend;
    }

    @Override
    BigDecimal calculateSalary() {
        return stipend;
    }

    @Override
    String salaryDetails() {
        return "Fixed stipend " + Money.format(stipend);
    }
}

final class Money {
    private Money() {
    }

    static String format(BigDecimal amount) {
        return String.format("Rs %,.2f", amount);
    }
}
