package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// 25.2: receives the form from form.html and shows the name and email
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");               // so names like José arrive correctly
        String name = trim(request.getParameter("name"));   // matches name="name" in the form
        String email = trim(request.getParameter("email"));

        response.setContentType("text/html;charset=UTF-8");
        // the browser checks the form too, but anyone can send a request without it, so check again here
        if (name.isEmpty() || email.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(Html.page("Missing details",
                    "<h1>Please fill in both fields</h1><p><a href=\"form.html\">Try again</a></p>"));
            return;
        }
        response.getWriter().print(Html.page("Registered", """
                <h1>Thank you!</h1>
                <p>Name: %s</p>
                <p>Email: %s</p>
                """.formatted(Html.escape(name), Html.escape(email))));
    }

    // a GET (for example, typing the address) has no form data, so send the user to the form
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect("form.html");
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();           // null if the field wasn't sent at all
    }
}
