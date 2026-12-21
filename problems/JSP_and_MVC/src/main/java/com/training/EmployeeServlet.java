package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

// 27.4, Controller: loads employees from the database and forwards them to a JSP (the View)
@WebServlet("/employees")
public class EmployeeServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("employees", new EmployeeDao().findAll());
        } catch (SQLException e) {
            log("Could not load employees", e);          // the full details go to Tomcat's log
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("error", explain(e));   // a short message for the page
        }
        request.getRequestDispatcher("/WEB-INF/views/employees.jsp").forward(request, response);
    }

    private static String explain(SQLException e) {
        return switch (String.valueOf(e.getSQLState())) {
            case "42P01" -> "The employee table doesn't exist yet. Run sql/employee.sql first.";
            case "28P01" -> "Wrong database user name or password. Check db.properties.";
            case "08001" -> "Could not reach the database. Is PostgreSQL running?";
            default -> e.getMessage();
        };
    }
}
