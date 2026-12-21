package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;

// The receipt. Only orders placed in this session can be opened, so changing ?id= in the
// address bar doesn't show someone else's order.
@WebServlet("/order")
public class OrderServlet extends ShopServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            Integer id = Shop.intParam(request, "id");
            HttpSession session = request.getSession(false);
            Optional<Order> order = id == null || session == null || !Shop.myOrders(session).contains(id)
                    ? Optional.empty() : Shop.orders(getServletContext()).find(id);
            if (order.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Order not found");
                return;
            }
            request.setAttribute("order", order.get());
            request.getRequestDispatcher("/WEB-INF/views/order.jsp").forward(request, response);
        });
    }
}
