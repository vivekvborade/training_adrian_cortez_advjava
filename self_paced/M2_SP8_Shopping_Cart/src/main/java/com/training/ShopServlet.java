package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

// The common error handling for every servlet of the shop: a database problem or a shop
// that couldn't start shows a friendly page (503) instead of a stack trace.
abstract class ShopServlet extends HttpServlet {
    @FunctionalInterface
    interface Action {
        void run() throws ShopUnavailableException, SQLException, ServletException, IOException;
    }

    protected void safely(HttpServletRequest request, HttpServletResponse response, Action action)
            throws ServletException, IOException {
        try {
            action.run();
        } catch (ShopUnavailableException e) {
            unavailable(request, response, e.getMessage());
        } catch (SQLException e) {
            log("Database error", e);                     // the details go to Tomcat's log only
            unavailable(request, response, "Sorry, " + Database.explain(e) + " Please try again later.");
        }
    }

    private static void unavailable(HttpServletRequest request, HttpServletResponse response, String message)
            throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);   // 503
        request.setAttribute("message", message);
        request.getRequestDispatcher("/WEB-INF/views/unavailable.jsp").forward(request, response);
    }
}
