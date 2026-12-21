package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

// 26.5: a logout servlet that invalidates the session
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    // POST, from the button on the welcome page. Logging out changes something, so it shouldn't be a
    // plain link: another website could make your browser open a GET link without you noticing.
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();                        // the server forgets this session and everything in it
        }
        response.sendRedirect("login?from=loggedout");
    }

    // typing /logout in the address bar: just go to the login page
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect("login");
    }
}
