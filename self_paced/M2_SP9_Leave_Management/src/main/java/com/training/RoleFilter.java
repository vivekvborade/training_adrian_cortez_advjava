package com.training;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;

// Only one role may use the URLs under it. Hiding a menu link is not enough: anyone can
// type /manager/requests into the address bar, so the server must refuse it (403).
// It also checks for a login itself, so it doesn't matter which filter Tomcat runs first.
abstract class RoleFilter extends HttpFilter {
    private final Role allowed;

    RoleFilter(Role allowed) {
        this.allowed = allowed;
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        Optional<User> user = Web.currentUser(request);
        if (user.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/login");
        } else if (user.get().role() != allowed) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "This page is only for " + allowed.name().toLowerCase() + "s.");
        } else {
            chain.doFilter(request, response);
        }
    }
}
