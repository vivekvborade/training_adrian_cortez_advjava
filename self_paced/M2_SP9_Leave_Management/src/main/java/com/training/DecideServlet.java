package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// POST only: approve or reject one request, then back to the list
@WebServlet("/manager/decide")
public class DecideServlet extends BaseServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        safely(request, response, () -> {
            Integer id = intParam(request, "id");
            String decision = String.valueOf(request.getParameter("decision"));
            String comment = request.getParameter("comment") == null ? "" : request.getParameter("comment").strip();

            LeaveStatus status = switch (decision) {
                case "approve" -> LeaveStatus.APPROVED;
                case "reject" -> LeaveStatus.REJECTED;
                default -> null;
            };
            if (id == null || status == null) {
                flashError(request, "Please choose Approve or Reject.");
            } else if (status == LeaveStatus.REJECTED && comment.isEmpty()) {
                flashError(request, "Please give a reason when rejecting request #" + id + ".");
            } else if (comment.length() > 300) {
                flashError(request, "Please keep the comment under 300 characters.");
            } else if (leaves().decide(id, user(request).id(), status, comment)) {
                flash(request, "Request #" + id + " was " + status.name().toLowerCase() + ".");
            } else {
                flashError(request, "Request #" + id + " can't be decided: it isn't from your team, or it was already decided or cancelled.");
            }
            redirect(request, response, "/manager/requests");
        });
    }
}
