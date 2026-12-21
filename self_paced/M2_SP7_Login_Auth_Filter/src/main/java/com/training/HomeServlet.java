package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Protected by AuthFilter, so there's no login check here
@WebServlet("/app/home")
public class HomeServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // whole minutes; dividing in the JSP would show "15.0"
        request.setAttribute("timeoutMinutes", request.getSession().getMaxInactiveInterval() / 60);
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
