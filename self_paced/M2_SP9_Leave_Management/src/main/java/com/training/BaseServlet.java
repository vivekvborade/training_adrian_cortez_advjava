package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

// What every controller shares: finding the DAOs, the logged-in user, one-time messages,
// and turning a database problem into a friendly 503 page instead of a stack trace.
abstract class BaseServlet extends HttpServlet {
    @FunctionalInterface
    interface Action {
        void run() throws AppUnavailableException, SQLException, ServletException, IOException;
    }

    protected void safely(HttpServletRequest request, HttpServletResponse response, Action action)
            throws ServletException, IOException {
        try {
            action.run();
        } catch (AppUnavailableException e) {
            unavailable(request, response, e.getMessage());
        } catch (SQLException e) {
            log("Database error", e);                      // details go to Tomcat's log only
            unavailable(request, response, "Sorry, " + Database.explain(e) + " Please try again later.");
        }
    }

    protected EmployeeDao employees() throws AppUnavailableException {
        return dao(EmployeeDao.class);
    }

    protected LeaveDao leaves() throws AppUnavailableException {
        return dao(LeaveDao.class);
    }

    private <T> T dao(Class<T> type) throws AppUnavailableException {
        T dao = type.cast(getServletContext().getAttribute(type.getName()));
        if (dao == null) {
            throw new AppUnavailableException();
        }
        return dao;
    }

    // the filters guarantee a user is there for every page except /login
    protected static User user(HttpServletRequest request) {
        return (User) request.getSession().getAttribute(Web.USER);
    }

    protected static void view(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(request, response);
    }

    protected static void redirect(HttpServletRequest request, HttpServletResponse response, String path) throws IOException {
        response.sendRedirect(request.getContextPath() + path);
    }

    protected static void flash(HttpServletRequest request, String message) {
        request.getSession().setAttribute("flash", message);
    }

    protected static void flashError(HttpServletRequest request, String message) {
        request.getSession().setAttribute("flashError", message);
    }

    protected static Integer intParam(HttpServletRequest request, String name) {
        try {
            return Integer.valueOf(request.getParameter(name).trim());
        } catch (NullPointerException | NumberFormatException e) {
            return null;
        }
    }

    private static void unavailable(HttpServletRequest request, HttpServletResponse response, String message)
            throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        request.setAttribute("message", message);
        view(request, response, "unavailable");
    }
}
