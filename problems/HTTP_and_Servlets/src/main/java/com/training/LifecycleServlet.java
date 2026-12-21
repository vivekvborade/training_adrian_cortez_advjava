package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

// 25.5: logs a message in init() and destroy()
//
// WHEN EACH ONE RUNS
// - init() runs once, the first time someone opens /lifecycle (not when Tomcat starts),
//   because there is no loadOnStartup. With @WebServlet(value = "/lifecycle", loadOnStartup = 1)
//   it would run when the application starts instead.
// - service() / doGet() runs for every request, all on the same object.
// - destroy() runs once, when the application stops: Tomcat shuts down, or the WAR is removed or replaced.
//
// log() writes to Tomcat's logs folder, in the file localhost.<date>.log.
@WebServlet("/lifecycle")
public class LifecycleServlet extends HttpServlet {
    private LocalDateTime createdAt;
    // AtomicInteger: many requests can arrive at the same time, on different threads
    private final AtomicInteger requests = new AtomicInteger();

    @Override
    public void init() {
        createdAt = LocalDateTime.now();
        log("LifecycleServlet init() at " + createdAt);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int count = requests.incrementAndGet();
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().print(Html.page("Lifecycle", """
                <h1>Servlet lifecycle</h1>
                <p>init() ran at %s.</p>
                <p>doGet() has run %d time(s) since then. Refresh to see it go up.</p>
                <p>destroy() will run when the application stops. Check Tomcat's logs folder for both messages.</p>
                """.formatted(createdAt, count)));
    }

    @Override
    public void destroy() {
        log("LifecycleServlet destroy() after " + requests.get() + " request(s)");
    }
}
