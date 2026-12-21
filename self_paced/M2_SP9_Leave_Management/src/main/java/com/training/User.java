package com.training;

import java.io.Serializable;

// The logged-in person, kept in the HttpSession
public record User(int id, String username, String fullName, Role role) implements Serializable {
    public boolean isManager() {                         // ${sessionScope.user.manager} in a JSP
        return role == Role.MANAGER;
    }
}
