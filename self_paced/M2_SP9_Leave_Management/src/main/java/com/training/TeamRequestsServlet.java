package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// A manager's view: the team's pending requests to decide, and recent decisions
@WebServlet("/manager/requests")
public class TeamRequestsServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            int managerId = user(request).id();
            request.setAttribute("pendingRequests", leaves().findPendingForManager(managerId));
            request.setAttribute("decided", leaves().findDecidedForManager(managerId));
            view(request, response, "team-requests");
        });
    }
}
