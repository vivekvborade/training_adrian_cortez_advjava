package com.training;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;

final class Web {
    static final String USER = "user";                     // session attribute: the logged-in User

    private Web() {
    }

    static Optional<User> currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? Optional.empty() : Optional.ofNullable((User) session.getAttribute(USER));
    }
}
