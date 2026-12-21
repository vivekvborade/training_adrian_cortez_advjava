package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// 25.4: adds two numbers sent as query parameters, for example /add?a=5&b=7
@WebServlet("/add")
public class AddServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        String a = request.getParameter("a");                // the part after ?a=
        String b = request.getParameter("b");

        try {
            long x = Long.parseLong(a.trim());
            long y = Long.parseLong(b.trim());
            long sum = Math.addExact(x, y);                  // throws instead of giving a wrong answer if too big
            response.getWriter().print(Html.page("Sum", "<h1>" + x + " + " + y + " = " + sum + "</h1>"));
        } catch (NullPointerException | NumberFormatException | ArithmeticException e) {
            // null: a or b is missing; NumberFormatException: not a whole number; ArithmeticException: too big
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);      // 400: the request was wrong
            response.getWriter().print(Html.page("Can't add these", """
                    <h1>Please send two whole numbers</h1>
                    <p>For example: <a href="add?a=5&amp;b=7">add?a=5&amp;b=7</a></p>
                    <p>You sent a = %s, b = %s</p>
                    """.formatted(Html.escape(String.valueOf(a)), Html.escape(String.valueOf(b)))));
        }
    }
}
