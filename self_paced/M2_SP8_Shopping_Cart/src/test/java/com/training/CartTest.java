package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CartTest {
    private static final Product LAPTOP = new Product(1, "Laptop", new BigDecimal("55999.00"), 5);
    private static final Product CABLE = new Product(2, "USB-C Cable", new BigDecimal("249.50"), 100);
    private final Cart cart = new Cart();

    @Test
    void addingTheSameProductAddsUp() throws CartException {
        cart.add(CABLE, 2);
        assertEquals(5, cart.add(CABLE, 3));

        assertEquals(1, cart.getLines().size());
        assertEquals(5, cart.getItemCount());
    }

    @Test
    void theTotalIsPriceTimesQuantityForEveryLine() throws CartException {
        cart.add(LAPTOP, 2);                            // 111998.00
        cart.add(CABLE, 3);                             //    748.50

        assertEquals(new BigDecimal("112746.50"), cart.getTotal());
    }

    @Test
    void theTotalChangesWithTheQuantity() throws CartException {
        cart.add(CABLE, 1);
        cart.setQuantity(CABLE, 4);

        assertEquals(new BigDecimal("998.00"), cart.getTotal());
    }

    @Test
    void quantityZeroAndRemoveTakeTheLineOut() throws CartException {
        cart.add(LAPTOP, 1);
        cart.add(CABLE, 1);
        cart.setQuantity(LAPTOP, 0);
        cart.remove(CABLE.id());

        assertTrue(cart.isEmpty());
        assertEquals(BigDecimal.ZERO, cart.getTotal());
    }

    @Test
    void youCantBuyMoreThanIsInStock() throws CartException {
        cart.add(LAPTOP, 4);

        CartException e = assertThrows(CartException.class, () -> cart.add(LAPTOP, 2));   // 6 > 5
        assertEquals("Only 5 Laptop left in stock.", e.getMessage());
        assertEquals(4, cart.getItemCount());           // unchanged
    }

    @Test
    void anOutOfStockProductCantBeAdded() {
        Product headphones = new Product(5, "Headphones", new BigDecimal("1899.00"), 0);

        CartException e = assertThrows(CartException.class, () -> cart.add(headphones, 1));
        assertEquals("Headphones is out of stock.", e.getMessage());
    }

    @Test
    void badQuantitiesAreRefused() throws CartException {
        assertThrows(CartException.class, () -> cart.add(CABLE, 0));
        assertThrows(CartException.class, () -> cart.add(CABLE, -1));
        assertThrows(CartException.class, () -> cart.add(CABLE, 100));                   // more than 99
        assertThrows(CartException.class, () -> cart.setQuantity(CABLE, 2));             // not in the cart
        assertTrue(cart.isEmpty());
    }

    @Test
    void linesKeepTheOrderTheyWereAddedIn() throws CartException {
        cart.add(CABLE, 1);
        cart.add(LAPTOP, 1);

        assertEquals(List.of("USB-C Cable", "Laptop"), cart.getLines().stream().map(Cart.Line::name).toList());
    }

    @Test
    void theLinesListIsACopy() throws CartException {
        cart.add(CABLE, 1);
        cart.getLines().clear();

        assertEquals(1, cart.getLines().size());
    }
}
