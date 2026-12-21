package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// An employee's own requests. POST cancels one that is still pending.
@WebServlet("/employee/requests")
public class MyRequestsServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            request.setAttribute("requests", leaves().findByEmployee(user(request).id()));
            view(request, response, "my-requests");
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            Integer id = intParam(request, "id");
            if (id != null && leaves().cancel(id, user(request).id())) {
                flash(request, "Request #" + id + " was cancelled.");
            } else {
                flashError(request, "That request can't be cancelled. Only your own pending requests can.");
            }
            redirect(request, response, "/employee/requests");
        });
    }
}
