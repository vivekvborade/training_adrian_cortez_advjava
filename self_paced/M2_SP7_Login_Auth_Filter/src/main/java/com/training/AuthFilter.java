package com.training;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

// Guards every URL under /app/. Runs BEFORE the servlet:
//   1. logged in (user in the session)  -> let the request through
//   2. a valid remember-me cookie       -> start a new session, then let it through
//   3. neither                          -> redirect to the login page, remembering where they wanted to go
@WebFilter("/app/*")
public class AuthFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // protected pages must not be kept by the browser: after logout, Back mustn't show them
        response.setHeader("Cache-Control", "no-store");

        if (Auth.currentUser(request).isPresent()) {
            chain.doFilter(request, response);
            return;
        }

        Optional<String> cookie = Auth.rememberCookie(request);
        if (cookie.isPresent()) {
            RememberMeTokens tokens = Auth.tokens(getServletContext());
            Optional<RememberMeTokens.Login> login = tokens.use(cookie.get());
            Optional<User> user = login.flatMap(l -> Auth.users(getServletContext()).find(l.username()));
            if (user.isPresent()) {
                Auth.startSession(request, user.get(), "remember-me cookie");
                Auth.setRememberCookie(request, response, login.get().newCookieValue(), (int) tokens.lifetime().toSeconds());
                chain.doFilter(request, response);
                return;
            }
            Auth.clearRememberCookie(request, response);   // a bad, used or expired cookie: remove it
        }

        // not logged in: sendRedirect, so the address bar shows /login and the login form posts to /login
        StringBuilder login = new StringBuilder(request.getContextPath()).append("/login");
        String sep = "?";
        if ("GET".equals(request.getMethod())) {           // only a GET page is worth coming back to
            String wanted = request.getRequestURI() + (request.getQueryString() == null ? "" : "?" + request.getQueryString());
            login.append(sep).append("next=").append(URLEncoder.encode(wanted, StandardCharsets.UTF_8));
            sep = "&";
        }
        if (request.getRequestedSessionId() != null && !request.isRequestedSessionIdValid()) {
            login.append(sep).append("expired=1");          // the browser had a session, but it timed out
        }
        response.sendRedirect(login.toString());
    }
}
