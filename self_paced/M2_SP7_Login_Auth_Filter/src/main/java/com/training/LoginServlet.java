package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private static final String VIEW = "/WEB-INF/views/login.jsp";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (Auth.currentUser(request).isPresent()) {        // already logged in: no need for the form
            response.sendRedirect(request.getContextPath() + "/app/home");
            return;
        }
        if (request.getParameter("loggedOut") != null) {
            request.setAttribute("info", "You have logged out.");
        } else if (request.getParameter("expired") != null) {
            request.setAttribute("info", "Your session expired after " + Auth.SESSION_MINUTES + " minutes. Please log in again.");
        }
        request.setAttribute("next", request.getParameter("next"));
        request.getRequestDispatcher(VIEW).forward(request, response);     // forward: just show the page
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String username = value(request, "username").trim().toLowerCase(Locale.ROOT);
        String password = value(request, "password");
        boolean remember = request.getParameter("remember") != null;
        String next = request.getParameter("next");

        Optional<User> user = Auth.users(getServletContext()).authenticate(username, password);
        if (user.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);           // 401
            request.setAttribute("error", "Wrong username or password.");      // the same for both: no hint which was wrong
            request.setAttribute("username", username);
            request.setAttribute("remember", remember);
            request.setAttribute("next", next);
            request.getRequestDispatcher(VIEW).forward(request, response);     // forward: keep what they typed
            return;
        }

        Auth.startSession(request, user.get(), "password");
        if (remember) {
            RememberMeTokens tokens = Auth.tokens(getServletContext());
            Auth.setRememberCookie(request, response, tokens.issue(username), (int) tokens.lifetime().toSeconds());
        }
        // sendRedirect after a successful POST: refreshing the next page won't send the password again
        response.sendRedirect(Auth.safeNext(request.getContextPath(), next));
    }

    private static String value(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value;
    }
}
