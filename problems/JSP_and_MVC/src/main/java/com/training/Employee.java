package com.training;

import java.math.BigDecimal;
import java.time.LocalDate;

// Model: one row of the employee table
public record Employee(int id, String name, String email, String department, BigDecimal salary, LocalDate joiningDate) {
}
