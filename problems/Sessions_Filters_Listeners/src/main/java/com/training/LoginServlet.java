package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

// 26.1: a login servlet that redirects to a welcome page on success
// 26.2: it stores the username in the HttpSession
@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    static final String USERNAME = "username";          // the session attribute's name

    // GET: show the form
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String message = "loggedout".equals(request.getParameter("from")) ? "<p>You have logged out.</p>" : "";
        showForm(response, message, "");
    }

    // POST: check the username and password the form sent
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        String username = trim(request.getParameter("username")).toLowerCase();
        String password = request.getParameter("password") == null ? "" : request.getParameter("password");

        if (!Users.check(username, password)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);            // 401
            // the same message for a wrong name or a wrong password, so nobody can guess which names exist
            showForm(response, "<p style=\"color:red\">Wrong username or password.</p>", username);
            return;
        }

        HttpSession session = request.getSession();      // makes a session if there isn't one yet
        request.changeSessionId();                       // a new id after login, so an old id someone stole is useless
        session.setAttribute(USERNAME, username);        // 26.2: remembered on the server until logout
        session.setMaxInactiveInterval(15 * 60);         // forgotten after 15 minutes with no requests

        // redirect: the browser asks for /welcome itself, so refreshing won't send the password again
        response.sendRedirect("welcome");
    }

    private static void showForm(HttpServletResponse response, String message, String username) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().print(Html.page("Log in", """
                <h1>Log in</h1>
                %s
                <form action="login" method="post">
                    <p><label>Username: <input type="text" name="username" value="%s" required></label></p>
                    <p><label>Password: <input type="password" name="password" required></label></p>
                    <p><button type="submit">Log in</button></p>
                </form>
                <p>Practice accounts: adrian / java123, admin / admin123</p>
                """.formatted(message, Html.escape(username))));
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
