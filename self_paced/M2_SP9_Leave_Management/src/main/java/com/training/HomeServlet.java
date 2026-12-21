package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// The start page after login; what it shows depends on the role
@WebServlet("/home")
public class HomeServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            User user = user(request);
            request.setAttribute("pending", user.isManager()
                    ? leaves().countPendingForManager(user.id())
                    : leaves().countPending(user.id()));
            view(request, response, "home");
        });
    }
}
