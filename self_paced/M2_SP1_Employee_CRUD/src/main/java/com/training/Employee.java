package com.training;

import java.math.BigDecimal;
import java.time.LocalDate;

// One row of the employee table. id is 0 for an employee that hasn't been saved yet.
public record Employee(int id, String name, String email, String department, BigDecimal salary, LocalDate joiningDate) {

    Employee withId(int newId) {
        return new Employee(newId, name, email, department, salary, joiningDate);
    }

    @Override
    public String toString() {
        return String.format("%-4d %-20s %-28s %-12s Rs %,14.2f  %s", id, name, email, department, salary, joiningDate);
    }

    static String header() {
        return String.format("%-4s %-20s %-28s %-12s %17s  %s", "ID", "NAME", "EMAIL", "DEPARTMENT", "SALARY", "JOINED");
    }
}
