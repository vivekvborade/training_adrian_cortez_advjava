package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;

@WebServlet("/login")
public class LoginServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (Web.currentUser(request).isPresent()) {
            redirect(request, response, "/home");
            return;
        }
        if (request.getParameter("loggedOut") != null) {
            request.setAttribute("info", "You have logged out.");
        }
        view(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            String username = String.valueOf(request.getParameter("username")).trim().toLowerCase(Locale.ROOT);
            String password = request.getParameter("password") == null ? "" : request.getParameter("password");

            Optional<EmployeeDao.Account> account = employees().findByUsername(username);
            boolean ok = account.isPresent()
                    ? PasswordHasher.matches(password.toCharArray(), account.get().passwordHash())
                    : falseAfterDummyCheck(password);
            if (!ok) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                request.setAttribute("error", "Wrong username or password.");
                request.setAttribute("username", username);
                view(request, response, "login");
                return;
            }
            HttpSession old = request.getSession(false);
            if (old != null) {
                old.invalidate();                          // a new session id after login (session fixation)
            }
            request.getSession(true).setAttribute(Web.USER, account.get().user());
            redirect(request, response, "/home");          // Post/Redirect/Get
        });
    }

    private static boolean falseAfterDummyCheck(String password) {
        PasswordHasher.checkDummy(password.toCharArray());     // as slow as a real check: no hint the name is wrong
        return false;
    }
}
