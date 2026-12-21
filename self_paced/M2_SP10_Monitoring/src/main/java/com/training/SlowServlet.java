package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// /slow?ms=300 waits that long, to see the time in the request log. At most 3 seconds.
@WebServlet("/slow")
public class SlowServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long ms;
        try {
            ms = Math.min(3_000, Math.max(0, Long.parseLong(request.getParameter("ms"))));
        } catch (NumberFormatException e) {
            ms = 500;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().println("Done after " + ms + " ms.");
    }
}
