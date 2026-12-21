package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

// Controller: GET shows the form, POST checks it (LeaveValidator) and saves it (LeaveDao)
@WebServlet("/employee/apply")
public class ApplyServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        showForm(request, response, LeaveForm.empty(), Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        LeaveForm form = new LeaveForm(request.getParameter("type"), request.getParameter("from"),
                request.getParameter("to"), request.getParameter("reason"));
        LeaveValidator.Result result = LeaveValidator.validate(form, LocalDate.now());
        if (!result.ok()) {
            showForm(request, response, form, result.errors());          // forward: keep the values and messages
            return;
        }
        safely(request, response, () -> {
            try {
                leaves().apply(user(request).id(), result, form.reason());
                flash(request, "Your request for " + result.days() + " working day(s) was sent to your manager.");
                redirect(request, response, "/employee/requests");       // redirect: Refresh won't apply twice
            } catch (LeaveException e) {
                showForm(request, response, form, Map.of("from", e.getMessage()));
            }
        });
    }

    private static void showForm(HttpServletRequest request, HttpServletResponse response, LeaveForm form,
                                 Map<String, String> errors) throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("errors", errors);
        request.setAttribute("types", LeaveType.values());
        request.setAttribute("today", LocalDate.now());
        view(request, response, "apply");
    }
}
