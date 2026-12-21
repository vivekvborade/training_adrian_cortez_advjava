package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

// 25.3: a servlet that shows the current date and time (the server's clock)
@WebServlet("/now")
public class DateTimeServlet extends HttpServlet {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy, HH:mm:ss (z)");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().print(Html.page("Date and time",
                "<h1>" + Html.escape(ZonedDateTime.now().format(FORMAT)) + "</h1><p>Refresh the page to update it.</p>"));
    }
}
