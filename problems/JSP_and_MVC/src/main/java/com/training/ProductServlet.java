package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// 27.2 and 27.3, Controller: gets the products, then lets a JSP draw them.
// /products uses products.jsp (c:forEach); /stock uses stock.jsp (c:if).
@WebServlet({"/products", "/stock"})
public class ProductServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("products", ProductCatalog.all());     // the JSP reads this as ${products}

        String view = request.getServletPath().equals("/stock") ? "stock.jsp" : "products.jsp";
        // forward: the same request goes on to the JSP; the address in the browser doesn't change
        request.getRequestDispatcher("/WEB-INF/views/" + view).forward(request, response);
    }
}
