package com.training;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// 25.1: a servlet that prints "Hello, Servlet" in the browser
@WebServlet("/hello")                                    // the address: http://localhost:8081/servlets/hello
public class HelloServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().print(Html.page("Hello", "<h1>Hello, Servlet</h1>"));
    }
}
