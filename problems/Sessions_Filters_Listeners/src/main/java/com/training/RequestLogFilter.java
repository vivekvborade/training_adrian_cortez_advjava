package com.training;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// 26.4: a filter that logs every request URL
//
// "/*" means every request to this application passes through here first, before any servlet.
// The messages go to Tomcat's logs folder, in localhost.<date>.log.
@WebFilter("/*")
public class RequestLogFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);           // let the request continue to the servlet
        } finally {
            // runs after the servlet has finished, so we also know the status and the time taken
            String query = request.getQueryString() == null ? "" : "?" + request.getQueryString();
            getServletContext().log(String.format("%s %s%s -> %d (%d ms)",
                    request.getMethod(), request.getRequestURL(), query,
                    response.getStatus(), (System.nanoTime() - start) / 1_000_000));
        }
    }
}
