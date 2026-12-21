package com.training;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The shopping cart, kept in the HttpSession (one per browser). Serializable, because Tomcat
// saves sessions to disk when it stops. "synchronized" because two browser tabs can send
// requests for the same session at the same time.
public class Cart implements Serializable {
    public static final int MAX_PER_PRODUCT = 99;

    // one line of the cart; the price is the one shown when it was added
    public record Line(int productId, String name, BigDecimal unitPrice, int quantity) implements Serializable {
        public BigDecimal subtotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }

    private final Map<Integer, Line> lines = new LinkedHashMap<>();   // keeps the order items were added

    // adds to what's already there; returns the new quantity
    public synchronized int add(Product product, int quantity) throws CartException {
        Line old = lines.get(product.id());
        int wanted = (old == null ? 0 : old.quantity()) + quantity;
        check(product, wanted);
        lines.put(product.id(), new Line(product.id(), product.name(), product.price(), wanted));
        return wanted;
    }

    // sets the quantity; 0 removes the line
    public synchronized void setQuantity(Product product, int quantity) throws CartException {
        if (quantity == 0) {
            lines.remove(product.id());
            return;
        }
        if (!lines.containsKey(product.id())) {
            throw new CartException(product.name() + " is not in your cart.");
        }
        check(product, quantity);
        lines.put(product.id(), new Line(product.id(), product.name(), product.price(), quantity));
    }

    public synchronized void remove(int productId) {
        lines.remove(productId);
    }

    public synchronized void clear() {
        lines.clear();
    }

    // getters, so the JSP can write ${cart.lines}, ${cart.total} and ${cart.itemCount}.
    // ("empty" is a reserved word in EL, so a JSP checks ${empty cart.lines} instead of ${cart.empty}.)
    public synchronized List<Line> getLines() {
        return new ArrayList<>(lines.values());        // a copy: the JSP can't change the cart
    }

    public synchronized BigDecimal getTotal() {
        return lines.values().stream().map(Line::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public synchronized int getItemCount() {
        return lines.values().stream().mapToInt(Line::quantity).sum();
    }

    public synchronized boolean isEmpty() {
        return lines.isEmpty();
    }

    private static void check(Product product, int quantity) throws CartException {
        if (quantity < 1) {
            throw new CartException("The quantity must be at least 1.");
        }
        if (quantity > MAX_PER_PRODUCT) {
            throw new CartException("You can buy at most " + MAX_PER_PRODUCT + " of one product.");
        }
        if (product.stock() == 0) {
            throw new CartException(product.name() + " is out of stock.");
        }
        if (quantity > product.stock()) {
            throw new CartException("Only " + product.stock() + " " + product.name() + " left in stock.");
        }
    }
}
