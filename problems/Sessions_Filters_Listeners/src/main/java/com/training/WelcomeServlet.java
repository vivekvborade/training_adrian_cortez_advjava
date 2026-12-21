package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

// 26.1 and 26.2: the welcome page, which reads the username from the session
@WebServlet("/welcome")
public class WelcomeServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);    // false: don't make a new session, just look for one
        String username = session == null ? null : (String) session.getAttribute(LoginServlet.USERNAME);

        if (username == null) {                             // not logged in, or the session timed out
            response.sendRedirect("login");
            return;
        }

        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().print(Html.page("Welcome", """
                <h1>Welcome, %s!</h1>
                <p>Your username comes from the session (id ending ...%s).</p>
                <form action="logout" method="post"><button type="submit">Log out</button></form>
                """.formatted(Html.escape(username), session.getId().substring(session.getId().length() - 4))));
    }
}
