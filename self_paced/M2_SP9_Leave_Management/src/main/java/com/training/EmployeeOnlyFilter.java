package com.training;

import jakarta.servlet.annotation.WebFilter;

@WebFilter("/employee/*")
public class EmployeeOnlyFilter extends RoleFilter {
    public EmployeeOnlyFilter() {
        super(Role.EMPLOYEE);
    }
}
