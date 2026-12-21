package com.training;

import jakarta.servlet.annotation.WebFilter;

@WebFilter("/manager/*")
public class ManagerOnlyFilter extends RoleFilter {
    public ManagerOnlyFilter() {
        super(Role.MANAGER);
    }
}
