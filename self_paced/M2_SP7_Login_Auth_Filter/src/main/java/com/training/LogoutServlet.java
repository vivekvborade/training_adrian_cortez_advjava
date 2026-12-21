package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

// POST only (a GET gives 405): a link or an image on another site can't log you out
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Auth.rememberCookie(request).ifPresent(Auth.tokens(getServletContext())::revoke);   // the token stops working
        Auth.clearRememberCookie(request, response);                                       // and the browser forgets it
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        // the browser forgets the old session id too, so its next visit isn't mistaken for a timed-out session
        Cookie sessionCookie = new Cookie("JSESSIONID", "");
        sessionCookie.setPath(request.getContextPath().isEmpty() ? "/" : request.getContextPath());
        sessionCookie.setHttpOnly(true);
        sessionCookie.setMaxAge(0);
        response.addCookie(sessionCookie);
        response.sendRedirect(request.getContextPath() + "/login?loggedOut=1");
    }
}
