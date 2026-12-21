package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/products")
public class ProductsServlet extends ShopServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            request.setAttribute("products", Shop.products(getServletContext()).findAll());
            request.getRequestDispatcher("/WEB-INF/views/products.jsp").forward(request, response);
        });
    }
}
