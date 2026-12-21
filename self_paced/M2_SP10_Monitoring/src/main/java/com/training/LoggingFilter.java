package com.training;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Times every request and writes one line to logs/monitoring-requests.log:
//   2026-12-20 21:40:12.345 GET /monitoring/home?page=2 -> 200 in 12 ms
// It's the first filter in web.xml, so its time includes everything after it.
public class LoggingFilter extends HttpFilter {
    private static final Logger REQUESTS = LoggerFactory.getLogger("requests");
    private static final Logger LOG = LoggerFactory.getLogger(LoggingFilter.class);
    static final String ERROR_ID = "errorId";              // request attribute the 500 page shows

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        long start = System.nanoTime();
        int status = 0;
        try {
            chain.doFilter(request, response);             // the servlet runs here
            status = response.getStatus();
        } catch (IOException | ServletException | RuntimeException e) {
            // the response still says 200, but Tomcat is about to send a 500 page
            status = 500;
            String errorId = UUID.randomUUID().toString().substring(0, 8);
            request.setAttribute(ERROR_ID, errorId);       // the 500 page shows it, so a user can report it
            LOG.error("Request failed, error id {}: {} {}", errorId, request.getMethod(), request.getRequestURI(), e);
            throw e;
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            String line = line(request.getMethod(), request.getRequestURI(), request.getQueryString(), status, millis);
            REQUESTS.info(line);
            RequestStats stats = (RequestStats) getServletContext().getAttribute(RequestStats.class.getName());
            if (stats != null) {
                stats.record(line, status, millis);
            }
        }
    }

    // GET /monitoring/home?page=2 -> 200 in 12 ms
    static String line(String method, String uri, String query, int status, long millis) {
        String target = query == null ? uri : uri + "?" + query;
        return clean(method) + " " + clean(target) + " -> " + status + " in " + millis + " ms";
    }

    // No line breaks or other control characters from the request get into the log,
    // so nobody can write a fake extra log line ("log injection"). Very long URLs are cut.
    static String clean(String text) {
        StringBuilder out = new StringBuilder();
        text.codePoints().limit(300).forEach(c -> out.appendCodePoint(Character.isISOControl(c) ? '?' : c));
        return text.codePointCount(0, text.length()) > 300 ? out + "..." : out.toString();
    }
}
