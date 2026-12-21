package com.training;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

// Helpers shared by the servlets
final class Shop {
    static final String CART = "cart";
    static final String FLASH = "flash";
    static final String FLASH_ERROR = "flashError";
    static final String MY_ORDERS = "myOrders";

    private Shop() {
    }

    static ProductDao products(ServletContext context) throws ShopUnavailableException {
        return dao(context, ProductDao.class);
    }

    static OrderDao orders(ServletContext context) throws ShopUnavailableException {
        return dao(context, OrderDao.class);
    }

    private static <T> T dao(ServletContext context, Class<T> type) throws ShopUnavailableException {
        T dao = type.cast(context.getAttribute(type.getName()));
        if (dao == null) {
            throw new ShopUnavailableException();
        }
        return dao;
    }

    // the cart of this browser's session; made the first time it's needed
    static Cart cart(HttpServletRequest request) {
        HttpSession session = request.getSession();
        synchronized (session) {                         // two tabs at once must not make two carts
            Cart cart = (Cart) session.getAttribute(CART);
            if (cart == null) {
                cart = new Cart();
                session.setAttribute(CART, cart);
            }
            return cart;
        }
    }

    // the ids of orders placed in this session: only these receipts may be opened
    @SuppressWarnings("unchecked")
    static Set<Integer> myOrders(HttpSession session) {
        synchronized (session) {
            Set<Integer> ids = (Set<Integer>) session.getAttribute(MY_ORDERS);
            if (ids == null) {
                ids = new HashSet<>();
                session.setAttribute(MY_ORDERS, ids);
            }
            return ids;
        }
    }

    // A "flash" message survives exactly one redirect: it's put in the session here,
    // and the JSP shows it and removes it (<c:remove>).
    static void flash(HttpServletRequest request, String message) {
        request.getSession().setAttribute(FLASH, message);
    }

    static void flashError(HttpServletRequest request, String message) {
        request.getSession().setAttribute(FLASH_ERROR, message);
    }

    static void redirect(HttpServletRequest request, HttpServletResponse response, String path) throws IOException {
        response.sendRedirect(request.getContextPath() + path);
    }

    // null if the parameter is missing or not a whole number
    static Integer intParam(HttpServletRequest request, String name) {
        try {
            return Integer.valueOf(request.getParameter(name).trim());
        } catch (NullPointerException | NumberFormatException e) {
            return null;
        }
    }
}
