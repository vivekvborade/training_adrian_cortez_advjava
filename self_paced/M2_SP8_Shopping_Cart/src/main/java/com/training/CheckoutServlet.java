package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// POST only: saves the order in one transaction, empties the cart, and redirects to the receipt
@WebServlet("/checkout")
public class CheckoutServlet extends ShopServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            Cart cart = Shop.cart(request);
            synchronized (cart) {                        // a double-click must not place two orders
                try {
                    int orderId = Shop.orders(getServletContext()).placeOrder(cart.getLines());
                    cart.clear();                        // only after the commit worked
                    Shop.myOrders(request.getSession()).add(orderId);
                    Shop.redirect(request, response, "/order?id=" + orderId);
                } catch (CartException e) {
                    Shop.flashError(request, e.getMessage());     // the cart is kept, so they can fix it
                    Shop.redirect(request, response, "/cart");
                }
            }
        });
    }
}
