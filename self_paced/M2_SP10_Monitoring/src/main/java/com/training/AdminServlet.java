package com.training;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

// The admin page: active users, request numbers and the pool's connections.
// Protected by LocalOnlyFilter (see web.xml).
@WebServlet("/admin")
public class AdminServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var context = getServletContext();
        request.setAttribute("sessions", context.getAttribute(SessionCounter.class.getName()));
        request.setAttribute("stats", context.getAttribute(RequestStats.class.getName()));
        Duration up = Duration.between((Instant) context.getAttribute(AppLifecycle.STARTED), Instant.now());
        request.setAttribute("uptime", "%d h %02d min %02d s".formatted(up.toHours(), up.toMinutesPart(), up.toSecondsPart()));
        if (context.getAttribute(AppLifecycle.POOL) instanceof HikariDataSource pool) {
            HikariPoolMXBean bean = pool.getHikariPoolMXBean();
            request.setAttribute("poolName", pool.getPoolName());
            request.setAttribute("poolActive", bean.getActiveConnections());
            request.setAttribute("poolIdle", bean.getIdleConnections());
            request.setAttribute("poolTotal", bean.getTotalConnections());
            request.setAttribute("poolMax", pool.getMaximumPoolSize());
            request.setAttribute("poolWaiting", bean.getThreadsAwaitingConnection());
        }
        response.setHeader("Refresh", "10");               // the browser reloads it every 10 seconds
        request.getRequestDispatcher("/WEB-INF/views/admin.jsp").forward(request, response);
    }
}
