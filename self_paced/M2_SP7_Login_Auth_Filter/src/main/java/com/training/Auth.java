package com.training;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Optional;

// Small helpers shared by the login and logout servlets and the AuthFilter
public final class Auth {
    public static final String USER = "user";                 // session attribute: the logged-in User
    public static final int SESSION_MINUTES = 15;
    static final String REMEMBER_COOKIE = "remember_me";

    private Auth() {
    }

    public static UserStore users(ServletContext context) {
        return (UserStore) context.getAttribute(UserStore.class.getName());
    }

    public static RememberMeTokens tokens(ServletContext context) {
        return (RememberMeTokens) context.getAttribute(RememberMeTokens.class.getName());
    }

    public static Optional<User> currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);   // false: don't make a session just to look
        return session == null ? Optional.empty() : Optional.ofNullable((User) session.getAttribute(USER));
    }

    // a NEW session for the user. The old one (if any) is thrown away, so a session id
    // someone planted or saw before login is useless afterwards (session fixation).
    public static void startSession(HttpServletRequest request, User user, String how) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(SESSION_MINUTES * 60);  // also set in web.xml; this makes it certain
        session.setAttribute(USER, user);
        session.setAttribute("loggedInAt", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        session.setAttribute("loginMethod", how);
    }

    public static Optional<String> rememberCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        return cookies == null ? Optional.empty() : Arrays.stream(cookies)
                .filter(c -> REMEMBER_COOKIE.equals(c.getName())).map(Cookie::getValue).findFirst();
    }

    public static void setRememberCookie(HttpServletRequest request, HttpServletResponse response, String value, int maxAgeSeconds) {
        Cookie cookie = new Cookie(REMEMBER_COOKIE, value);
        cookie.setHttpOnly(true);                          // JavaScript can't read it, so an XSS bug can't steal it
        cookie.setSecure(request.isSecure());              // over HTTPS, the browser only sends it over HTTPS
        cookie.setAttribute("SameSite", "Lax");            // not sent with forms posted from other sites
        cookie.setPath(request.getContextPath().isEmpty() ? "/" : request.getContextPath());
        cookie.setMaxAge(maxAgeSeconds);                   // 0 = delete it now
        response.addCookie(cookie);
    }

    public static void clearRememberCookie(HttpServletRequest request, HttpServletResponse response) {
        setRememberCookie(request, response, "", 0);
    }

    // where to go after login. Only our own /app/ pages are allowed, so a link like
    // /login?next=https://evil.example can't send a user to another site (an "open redirect").
    public static String safeNext(String contextPath, String next) {
        String home = contextPath + "/app/home";
        if (next == null || !next.startsWith(contextPath + "/app/")
                || next.contains("//") || next.contains("\\") || next.chars().anyMatch(c -> c < 0x20)) {
            return home;
        }
        return next;
    }
}
