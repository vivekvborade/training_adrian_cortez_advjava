package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

// Controller: shows the form (GET), checks and saves it (POST)
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private static final String FORM = "/WEB-INF/views/register.jsp";
    private static final String SUCCESS = "/WEB-INF/views/success.jsp";

    private StudentDao dao;
    private String startupProblem;                      // set if the database couldn't be prepared

    @Override
    public void init() {
        try {
            dao = new StudentDao();
            dao.createTable();
        } catch (SQLException e) {
            startupProblem = e.getMessage();
            log("Registration is not available: " + startupProblem);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        showForm(request, response, StudentForm.empty(), Map.of(), null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");           // so names like "Zoë" arrive correctly
        StudentForm form = new StudentForm(request.getParameter("name"), request.getParameter("email"),
                request.getParameter("course"), request.getParameter("phone"));

        Map<String, String> errors = StudentValidator.validate(form);
        if (!errors.isEmpty()) {
            showForm(request, response, form, errors, null);          // back to the form, values kept
            return;
        }
        if (dao == null) {
            showForm(request, response, form, Map.of(), "Registration is not available right now. Please try again later.");
            return;
        }
        try {
            int id = dao.save(form);
            request.setAttribute("form", form.normalized());           // show what was actually saved
            request.setAttribute("id", id);
            request.getRequestDispatcher(SUCCESS).forward(request, response);    // forward: same request, the URL stays /register
        } catch (DuplicateEmailException e) {
            showForm(request, response, form, Map.of("email", e.getMessage()), null);
        } catch (SQLException e) {
            log("Could not save a registration", e);  // the details go to Tomcat's log, not to the user
            showForm(request, response, form, Map.of(), "Your registration could not be saved. Please try again later.");
        }
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, StudentForm form,
                          Map<String, String> errors, String problem) throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("errors", errors);
        request.setAttribute("problem", problem != null ? problem : startupProblem == null ? null
                : "Registration is not available right now. Please try again later.");
        request.setAttribute("courses", StudentValidator.COURSES);
        request.getRequestDispatcher(FORM).forward(request, response);
    }
}
