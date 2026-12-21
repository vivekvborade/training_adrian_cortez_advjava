package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// A second protected page, to show that the filter covers every /app/ URL
@WebServlet("/app/profile")
public class ProfileServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("tab", request.getParameter("tab"));
        request.getRequestDispatcher("/WEB-INF/views/profile.jsp").forward(request, response);
    }
}
