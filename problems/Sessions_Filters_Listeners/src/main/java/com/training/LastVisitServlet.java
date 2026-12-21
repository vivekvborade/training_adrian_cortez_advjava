package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

// 26.3: a cookie that stores the last visit time, and displays it
//
// A cookie is kept by the BROWSER and sent back with every request. A session is kept on the SERVER.
@WebServlet("/last-visit")
public class LastVisitServlet extends HttpServlet {
    static final String COOKIE = "lastVisit";
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy 'at' HH:mm:ss").withZone(ZoneId.systemDefault());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String previous = readCookie(request);

        // store "now" for next time; the value is a plain number, so it needs no special characters
        Cookie cookie = new Cookie(COOKIE, String.valueOf(System.currentTimeMillis()));
        cookie.setMaxAge(30 * 24 * 60 * 60);             // kept for 30 days, even after the browser closes
        cookie.setHttpOnly(true);                        // JavaScript on the page can't read it
        cookie.setPath(request.getContextPath());        // only sent to this application
        response.addCookie(cookie);

        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().print(Html.page("Last visit", previous == null
                ? "<h1>Welcome! This is your first visit.</h1><p>Refresh the page to see the cookie work.</p>"
                : "<h1>Your last visit was on " + Html.escape(previous) + "</h1>"));
    }

    // the time from the cookie, or null if there isn't one (or someone changed it to nonsense)
    private static String readCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {              // null, not empty, when there are no cookies
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE.equals(cookie.getName())) {
                try {
                    return FORMAT.format(Instant.ofEpochMilli(Long.parseLong(cookie.getValue())));
                } catch (RuntimeException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
