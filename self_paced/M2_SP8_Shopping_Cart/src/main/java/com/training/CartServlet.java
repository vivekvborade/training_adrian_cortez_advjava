package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;

// GET shows the cart. POST changes it, then redirects (Post/Redirect/Get),
// so pressing Refresh never adds the same item twice.
//   action=add     productId, quantity   (from the products page)
//   action=update  productId, quantity   (0 removes the line)
//   action=remove  productId
//   action=clear
@WebServlet("/cart")
public class CartServlet extends ShopServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Shop.cart(request);                              // so the JSP always has a cart to show
        request.getRequestDispatcher("/WEB-INF/views/cart.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        safely(request, response, () -> {
            Cart cart = Shop.cart(request);
            String action = String.valueOf(request.getParameter("action"));
            String back = "add".equals(action) ? "/products" : "/cart";

            if ("clear".equals(action)) {
                cart.clear();
                Shop.flash(request, "Your cart is empty now.");
                Shop.redirect(request, response, back);
                return;
            }

            Integer productId = Shop.intParam(request, "productId");
            Optional<Product> product = productId == null ? Optional.empty()
                    : Shop.products(getServletContext()).findById(productId);
            if (product.isEmpty()) {
                Shop.flashError(request, "That product doesn't exist.");
                Shop.redirect(request, response, back);
                return;
            }

            try {
                switch (action) {
                    case "add" -> {
                        int quantity = quantity(request);
                        int now = cart.add(product.get(), quantity);
                        Shop.flash(request, "Added " + quantity + " " + product.get().name() + " to your cart (" + now + " in total).");
                    }
                    case "update" -> {
                        cart.setQuantity(product.get(), quantity(request));
                        Shop.flash(request, "Your cart has been updated.");
                    }
                    case "remove" -> {
                        cart.remove(product.get().id());
                        Shop.flash(request, "Removed " + product.get().name() + " from your cart.");
                    }
                    default -> Shop.flashError(request, "Unknown action.");
                }
            } catch (CartException e) {
                Shop.flashError(request, e.getMessage());
            }
            Shop.redirect(request, response, back);
        });
    }

    private static int quantity(HttpServletRequest request) throws CartException {
        Integer quantity = Shop.intParam(request, "quantity");
        if (quantity == null || quantity < 0) {
            throw new CartException("Please enter a whole number for the quantity.");
        }
        return quantity;
    }
}
